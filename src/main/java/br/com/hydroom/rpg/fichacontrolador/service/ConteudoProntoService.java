package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultKitsProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseVantagemPreDefinidaDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Entrega a um jogo que já existe as classes e habilidades prontas, uma vez por jogo: o que o Mestre
 * apagar depois não volta. Só sai ou é trocado o que está igual ao que veio de fábrica; na dúvida, o que
 * está no jogo fica e o motivo vai para o log.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConteudoProntoService {

    private final JogoRepository jogoRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final HabilidadeConfigRepository habilidadeRepository;
    private final HabilidadeConfigService habilidades;
    private final DefaultHabilidadesProvider habilidadesProntas;
    private final DefaultClassesProntasProvider classesProntas;
    private final DefaultClassesProvider classesDeFabrica;
    private final DefaultKitsProvider kitsDeFabrica;
    private final GameConfigInitializerService initializer;
    private final ItensDoPadraoService itensDoPadrao;
    private final RecalculoFichasService recalculoFichas;
    private final Eventos eventos;

    @PersistenceContext
    private EntityManager entityManager;

    private enum Parte { DESCRICAO, BONUS, APTIDOES, VANTAGENS, PONTOS, KIT }

    /**
     * Quantas classes foram trocadas ou criadas; zero se o jogo já tinha recebido. A marca e o conteúdo
     * valem juntos.
     */
    @Transactional
    public int entregarClasses(Long jogoId) {
        if (jogoRepository.marcarClassesRaciaisProntas(jogoId) == 0) {
            return 0;
        }
        jogoRepository.marcarHabilidadesProntas(jogoId);

        int itens = criarItensDosKits(jogoId);
        int[] antigas = retirarHabilidadesAnteriores(jogoId);
        Map<Long, Set<Parte>> trocas = retirarPartesDeFabrica(jogoId);
        entityManager.flush();
        entityManager.clear();

        Jogo jogo = jogoRepository.findById(jogoId).orElseThrow();
        List<Long> comHabilidades = new ArrayList<>(classesDoCla(jogoId).keySet());
        int trocadas = porPartesNovas(jogo, trocas);
        List<ClassePersonagem> criadas = new ArrayList<>();
        int puladas = criarAsOutras(jogo, criadas);
        criadas.forEach(c -> comHabilidades.add(c.getId()));
        int entraram = habilidades.criarPadrao(jogo, comHabilidades).size();

        // Só agora: o requisito do item de classe ou de raça precisa achar a classe no jogo
        entityManager.flush();
        itens += criarItensNovos(jogoId, nome -> true);

        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        log.info("Jogo {}: classes trocadas {}, criadas {}, puladas {}; habilidades que saíram {}, ficaram {}, "
                + "entraram {}; itens criados {}", jogoId, trocadas, criadas.size(), puladas, antigas[0], antigas[1],
                entraram, itens);
        return trocadas + criadas.size();
    }

    private int criarItensDosKits(Long jogoId) {
        Set<String> dosKits = classesProntas.kits().stream().map(k -> chave(k.item())).collect(Collectors.toSet());
        return criarItensNovos(jogoId, nome -> dosKits.contains(chave(nome)));
    }

    /** Só os que nunca existiram no jogo: o que o Mestre apagou não volta. */
    private int criarItensNovos(Long jogoId, Predicate<String> quais) {
        List<String> novos = itensDoPadrao.previa(jogoId).stream()
                .filter(i -> i.situacao() == ItemDoPadraoResponse.Situacao.NOVO && quais.test(i.nome()))
                .map(ItemDoPadraoResponse::nome)
                .toList();
        return novos.isEmpty() ? 0 : itensDoPadrao.acrescentar(jogoId, novos).criados();
    }

    /** Devolve quantas das antigas saíram e quantas ficaram. */
    private int[] retirarHabilidadesAnteriores(Long jogoId) {
        List<HabilidadeConfig> doJogo = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        Map<Long, HabilidadeConfig> porId = doJogo.stream()
                .collect(Collectors.toMap(HabilidadeConfig::getId, h -> h));
        Map<String, DefaultHabilidadesProvider.Habilidade> antigas = habilidadesProntas.anteriores().stream()
                .collect(Collectors.toMap(a -> chave(a.nome()), a -> a, (a, b) -> a));
        Map<Long, String> classes = classesAtivas(jogoId).stream()
                .collect(Collectors.toMap(ClassePersonagem::getId, c -> chave(c.getNome())));
        Set<Long> emUso = new HashSet<>(entityManager.createQuery(
                        "select f.habilidadeConfig.id from FichaHabilidade f where f.habilidadeConfig.jogo.id = :jogo",
                        Long.class)
                .setParameter("jogo", jogoId).getResultList());

        Map<Long, HabilidadeConfig> saem = new LinkedHashMap<>();
        Map<Long, String> ficam = new LinkedHashMap<>();
        for (HabilidadeConfig h : doJogo) {
            var antiga = antigas.get(chave(h.getNome()));
            if (antiga == null) {
                continue;
            }
            if (emUso.contains(h.getId())) {
                ficam.put(h.getId(), "em uso");
            } else if (!igual(h, antiga, classes, porId)) {
                ficam.put(h.getId(), "alterada");
            } else {
                saem.put(h.getId(), h);
            }
        }
        // O que fica e evoluiu de outra segura a corrente inteira
        for (HabilidadeConfig fica : doJogo.stream().filter(h -> !saem.containsKey(h.getId())).toList()) {
            Set<Long> vistas = new HashSet<>();
            for (HabilidadeConfig a = anterior(fica, porId); a != null && vistas.add(a.getId());
                    a = anterior(a, porId)) {
                if (saem.remove(a.getId()) != null) {
                    ficam.put(a.getId(), ficam.getOrDefault(fica.getId(), "em uso"));
                }
            }
        }
        ficam.forEach((id, motivo) -> log.warn("Jogo {}: habilidade antiga {} '{}' fica: {}", jogoId, id,
                porId.get(id).getNome(), motivo));
        saem.values().forEach(HabilidadeConfig::delete);
        return new int[] {saem.size(), ficam.size()};
    }

    private static HabilidadeConfig anterior(HabilidadeConfig h, Map<Long, HabilidadeConfig> porId) {
        return h.getEvoluiDe() == null ? null : porId.get(h.getEvoluiDe().getId());
    }

    private static boolean igual(HabilidadeConfig h, DefaultHabilidadesProvider.Habilidade antiga,
                                 Map<Long, String> classes, Map<Long, HabilidadeConfig> porId) {
        HabilidadeConfig anterior = anterior(h, porId);
        boolean mesmaAnterior = antiga.evoluiDe() == null ? h.getEvoluiDe() == null
                : anterior != null && chave(anterior.getNome()).equals(chave(antiga.evoluiDe()));
        return mesmaAnterior
                && h.getNome().equals(antiga.nome())
                && Objects.equals(h.getDescricao(), antiga.descricao())
                && Objects.equals(h.getDanoEfeito(), antiga.danoEfeito())
                && Objects.equals(HabilidadeConfigService.semZero(h.getCustoEssencia()),
                        HabilidadeConfigService.semZero(antiga.custoEssencia()))
                && Objects.equals(h.getNivelMinimo(), antiga.nivelMinimo())
                && Tags.limpar(h.getTags()).equals(Tags.limpar(antiga.tags()))
                && h.getBadalares().isEmpty()
                && h.getClasseIds().stream().map(classes::get).collect(Collectors.toSet())
                        .equals(antiga.classes().stream().map(ConteudoProntoService::chave)
                                .collect(Collectors.toSet()));
    }

    /** As classes do clã que o jogo tem, pelo id, com o nome da pronta. */
    private Map<Long, String> classesDoCla(Long jogoId) {
        Map<String, String> doCla = classesProntas.get().stream()
                .filter(c -> c.racas().isEmpty() && !c.insolita())
                .collect(Collectors.toMap(c -> chave(c.nome()), DefaultClassesProntasProvider.Classe::nome));
        Map<Long, String> achadas = new LinkedHashMap<>();
        classesAtivas(jogoId).stream()
                .filter(c -> doCla.containsKey(chave(c.getNome())))
                .forEach(c -> achadas.put(c.getId(), doCla.get(chave(c.getNome()))));
        return achadas;
    }

    /**
     * Apaga de vez, das classes do clã, cada parte que está igual à de fábrica, e devolve quais foram. A
     * descrição é trocada depois, junto com as outras.
     */
    private Map<Long, Set<Parte>> retirarPartesDeFabrica(Long jogoId) {
        Map<String, ClasseConfigDTO> fabrica = classesDeFabrica.get().stream()
                .collect(Collectors.toMap(c -> chave(c.getNome()), c -> c));
        Map<Long, Set<Parte>> trocas = new LinkedHashMap<>();
        classesDoCla(jogoId).forEach((id, nome) -> {
            ClasseConfigDTO original = fabrica.get(chave(nome));
            if (original == null) {
                return;
            }
            ClassePersonagem classe = classeRepository.findById(id).orElseThrow();
            Set<Parte> iguais = new HashSet<>();
            for (Parte parte : Parte.values()) {
                if (deFabrica(classe, original, parte)) {
                    iguais.add(parte);
                } else {
                    log.warn("Jogo {}: classe '{}', parte {} alterada, fica como está", jogoId, classe.getNome(),
                            parte);
                }
            }
            if (iguais.contains(Parte.APTIDOES)) {
                zerarAptidoesDasFichas(id);
            }
            if (iguais.contains(Parte.BONUS)) {
                apagar("classe_bonus", "classe_id", id);
            }
            if (iguais.contains(Parte.APTIDOES)) {
                apagar("classe_aptidao_bonus", "classe_id", id);
            }
            if (iguais.contains(Parte.VANTAGENS)) {
                apagar("classe_vantagem_predefinida", "classe_personagem_id", id);
            }
            if (iguais.contains(Parte.PONTOS)) {
                apagar("classe_pontos_config", "classe_personagem_id", id);
            }
            if (iguais.contains(Parte.KIT)) {
                apagar("classe_equipamentos_iniciais", "classe_id", id);
            }
            trocas.put(id, iguais);
        });
        return trocas;
    }

    private boolean deFabrica(ClassePersonagem classe, ClasseConfigDTO original, Parte parte) {
        Long id = classe.getId();
        return switch (parte) {
            case DESCRICAO -> Objects.equals(classe.getDescricao(), original.getDescricao());
            case BONUS -> mesmas(id, "ClasseBonus e", "e.classe", "e.bonus.nome, e.valorPorNivel",
                    original.getBonusDefaults().stream()
                            .map(b -> linha(b.bonusNome(), b.valorPorNivel())).toList());
            case APTIDOES -> mesmas(id, "ClasseAptidaoBonus e", "e.classe", "e.aptidao.nome, e.bonus",
                    original.getAptidaoBonusDefaults().stream()
                            .map(a -> linha(a.aptidaoNome(), a.bonus())).toList());
            case PONTOS -> mesmas(id, "ClassePontosConfig e", "e.classePersonagem",
                    "e.nivel, e.pontosAtributo, e.pontosVantagem",
                    original.getPontosConfig().stream()
                            .map(p -> linha(p.nivel(), p.pontosAtributo(), p.pontosVantagem())).toList());
            case VANTAGENS -> mesmasVantagens(id, original.getVantagemPreDefinidaDefaults());
            case KIT -> Stream.of(kitsDeFabrica.getDefaultKits(), classesProntas.kitsDaPrimeiraVersao())
                    .anyMatch(kit -> mesmas(id, "ClasseEquipamentoInicial e", "e.classe",
                            "e.itemConfig.nome, e.grupoEscolha, e.quantidade, e.obrigatorio",
                            kit.stream().filter(k -> k.classe().equals(original.getNome()))
                                    .map(k -> linha(k.item(), k.grupo(), k.quantidade(), k.grupo() == null))
                                    .toList()));
        };
    }

    /** A contagem à parte pega a linha que aponta para um cadastro excluído e some da junção. */
    private boolean mesmas(Long classeId, String de, String dono, String colunas, List<String> esperadas) {
        List<String> noJogo = linhas(classeId, de, dono, colunas).stream().map(c -> linha(c)).toList();
        return contar(classeId, de, dono) == esperadas.size()
                && noJogo.stream().sorted().toList().equals(esperadas.stream().sorted().toList());
    }

    private boolean mesmasVantagens(Long classeId, List<ClasseVantagemPreDefinidaDefault> originais) {
        List<Object[]> noJogo = linhas(classeId, "ClasseVantagemPreDefinida e", "e.classePersonagem",
                "e.vantagemConfig.nome, e.vantagemConfig.sigla, e.nivel");
        if (noJogo.size() != originais.size()
                || contar(classeId, "ClasseVantagemPreDefinida e", "e.classePersonagem") != originais.size()) {
            return false;
        }
        List<Object[]> restantes = new ArrayList<>(noJogo);
        return originais.stream().allMatch(o -> restantes.stream()
                .filter(v -> (o.vantagemNome() != null && o.vantagemNome().equals(v[0])
                        || o.vantagemSigla() != null && o.vantagemSigla().equals(v[1]))
                        && Objects.equals(o.nivel() != null ? o.nivel() : 1, v[2]))
                .findFirst().map(restantes::remove).orElse(false));
    }

    /** Sempre duas colunas ou mais. */
    private List<Object[]> linhas(Long classeId, String de, String dono, String colunas) {
        return entityManager.createQuery("select " + colunas + " from " + de + " where " + dono + ".id = :classe",
                        Object[].class)
                .setParameter("classe", classeId).getResultList();
    }

    private long contar(Long classeId, String de, String dono) {
        return entityManager.createQuery("select count(e) from " + de + " where " + dono + ".id = :classe",
                        Long.class)
                .setParameter("classe", classeId).getSingleResult();
    }

    private static String linha(Object... campos) {
        return Stream.of(campos)
                .map(c -> c instanceof BigDecimal n ? n.stripTrailingZeros().toPlainString() : String.valueOf(c))
                .collect(Collectors.joining("|"));
    }

    /**
     * O recálculo não zera a aptidão que a classe deixou de dar. Valor diferente do bônus antigo é do
     * Mestre e fica; ficha morta ou abandonada não é recalculada, então também fica.
     */
    private void zerarAptidoesDasFichas(Long classeId) {
        for (Object[] antigo : linhas(classeId, "ClasseAptidaoBonus e", "e.classe", "e.aptidao.id, e.bonus")) {
            entityManager.createQuery("update FichaAptidao a set a.classe = 0 where a.classe = :bonus "
                            + "and a.aptidaoConfig.id = :aptidao and a.ficha.id in (select f.id from Ficha f "
                            + "where f.classe.id = :classe and f.deletedAt is null and f.status not in (:paradas))")
                    .setParameter("bonus", antigo[1])
                    .setParameter("aptidao", antigo[0])
                    .setParameter("classe", classeId)
                    .setParameter("paradas", List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA))
                    .executeUpdate();
        }
    }

    /** Também as linhas excluídas: elas ocupam a chave única. */
    private void apagar(String tabela, String coluna, Long classeId) {
        entityManager.createNativeQuery("delete from " + tabela + " where " + coluna + " = ?1")
                .setParameter(1, classeId)
                .executeUpdate();
    }

    /** Quantas classes do clã tiveram alguma parte trocada. */
    private int porPartesNovas(Jogo jogo, Map<Long, Set<Parte>> trocas) {
        Map<String, ClasseConfigDTO> prontas = classesProntas.comoClasses().stream()
                .collect(Collectors.toMap(c -> chave(c.getNome()), c -> c));
        List<ClassePersonagem> classes = new ArrayList<>();
        List<ClasseConfigDTO> partes = new ArrayList<>();
        List<DefaultKitsProvider.ItemDeKit> kits = new ArrayList<>();
        trocas.forEach((id, iguais) -> {
            if (iguais.isEmpty()) {
                return;
            }
            ClassePersonagem classe = classeRepository.findById(id).orElseThrow();
            ClasseConfigDTO nova = prontas.get(chave(classe.getNome()));
            if (iguais.contains(Parte.DESCRICAO)) {
                classe.setDescricao(nova.getDescricao());
            }
            if (iguais.contains(Parte.KIT)) {
                classesProntas.kits().stream().filter(k -> k.classe().equals(nova.getNome()))
                        .forEach(k -> kits.add(new DefaultKitsProvider.ItemDeKit(
                                classe.getNome(), k.item(), k.grupo(), k.quantidade())));
            }
            classes.add(classe);
            partes.add(ClasseConfigDTO.of(classe.getNome(), nova.getDescricao(), classe.getOrdemExibicao(),
                    iguais.contains(Parte.PONTOS) ? nova.getPontosConfig() : List.of(),
                    iguais.contains(Parte.BONUS) ? nova.getBonusDefaults() : List.of(),
                    iguais.contains(Parte.APTIDOES) ? nova.getAptidaoBonusDefaults() : List.of(),
                    iguais.contains(Parte.VANTAGENS) ? nova.getVantagemPreDefinidaDefaults() : List.of()));
        });
        initializer.completarClasses(jogo, classes, partes, kits);
        return classes.size();
    }

    /** As de raça e as insólitas. Devolve quantas foram puladas. */
    private int criarAsOutras(Jogo jogo, List<ClassePersonagem> criadas) {
        Map<String, Long> idPorRaca = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(r -> r.getDeletedAt() == null)
                .collect(Collectors.toMap(r -> chave(r.getNome()), Raca::getId, (a, b) -> a));
        Set<String> usados = new HashSet<>(classeRepository.nomesUsadosNoJogo(jogo.getId()));
        Map<String, DefaultClassesProntasProvider.Classe> entram = new HashMap<>();
        Map<String, List<Long>> racasDaClasse = new HashMap<>();
        int puladas = 0;
        for (var pronta : classesProntas.get()) {
            if (pronta.racas().isEmpty() && !pronta.insolita()) {
                continue;
            }
            List<Long> racaIds = pronta.racas().stream().map(r -> idPorRaca.get(chave(r))).filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
            if (usados.contains(chave(pronta.nome()))) {
                log.warn("Jogo {}: classe '{}' não entra, o nome já foi usado", jogo.getId(), pronta.nome());
                puladas++;
            } else if (!pronta.racas().isEmpty() && racaIds.isEmpty()) {
                log.warn("Jogo {}: classe '{}' não entra, o jogo não tem nenhuma raça dela", jogo.getId(),
                        pronta.nome());
                puladas++;
            } else {
                entram.put(pronta.nome(), pronta);
                racasDaClasse.put(pronta.nome(), racaIds);
            }
        }
        List<ClasseConfigDTO> dtos = classesProntas.comoClasses().stream()
                .filter(c -> entram.containsKey(c.getNome()))
                .toList();
        int ordem = classesAtivas(jogo.getId()).stream()
                .mapToInt(ClassePersonagem::getOrdemExibicao).max().orElse(0);
        for (ClasseConfigDTO dto : dtos) {
            dto.setOrdemExibicao(++ordem);
        }
        for (ClassePersonagem classe : initializer.criarClassesProntas(jogo, dtos, classesProntas.kits())) {
            classe.setRacaIds(racasDaClasse.get(classe.getNome()));
            if (entram.get(classe.getNome()).insolita()) {
                classe.setInsolita(true);
            }
            criadas.add(classe);
        }
        return puladas;
    }

    private List<ClassePersonagem> classesAtivas(Long jogoId) {
        return classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(c -> c.getDeletedAt() == null)
                .toList();
    }

    private static String chave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }
}
