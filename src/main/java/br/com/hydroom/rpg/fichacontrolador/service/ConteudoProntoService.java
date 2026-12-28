package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.CatalogoPadraoDeItens;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultItensProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultKitsProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseVantagemPreDefinidaDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ItemRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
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
    private final DefaultItensProvider itensDeFabrica;
    private final ItemConfigRepository itemRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;

    /** As 23 de fábrica que passaram do nível 3 para o 1. */
    private static final Set<String> VIRARAM_INICIAIS = Set.of(
            "Vínculo Vitalis", "Vinculum Sempiternum", "Sonicum Resonare", "Incantatio Dominium",
            "Toque da Eternidade", "Já Vi Isto", "Concentração de Zayphon", "Concentrar", "Proteção Natural",
            "Amaldiçoar com Cura", "Toque da Decadência", "Instinto Primitivo", "Colete em Desonra",
            "Conhecimento Inóspito", "Medir no Próprio Corpo", "Arma Ikarúz", "Tiro em Movimento", "Bloody Curse",
            "Mãos de Oficina", "Maestria em Espadas", "Olho de Lonart", "Absorver Impacto", "Saque por Instinto");

    /** As iniciais que não existiam: entram pelo nome, para o que o Mestre apagou não voltar. */
    private static final Set<String> INICIAIS_NOVAS = Set.of("Frasco de Cola", "Asa de Luz", "Tinta nos Olhos",
            "Olho de Avaliador", "Aceite, É de Coração", "Dardo da Odisseia",
            "Reversum Intentio",
            "Ferrum Di'umbra",
            "Lancea Yarun",
            "Manus Luminar",
            "Kiba no Celesta",
            "Corte do Códice",
            "Scriptum Vulnera",
            "Chamado de Oblivion");

    private record Troca(String classe, String raca) {}

    private static final Map<Troca, String> TROCAS = Map.of(
            new Troca("guerreiro", "atlas"), "Guerreiro Atlas",
            new Troca("guerreiro", "ikarúz"), "Dialteruz",
            new Troca("guerreiro", "anakarys"), "Kyrie",
            new Troca("necromante", "anakarys"), "Ceifador Sombrio",
            new Troca("fauno (herdeiro)", "karzarcryer"), "Lignus");

    private final FichaRepository fichaRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final ObjectProvider<FichaService> fichas;
    private final HabilidadeProgressaoService progressao;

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

    /**
     * Tira do jogo as 12 classes comuns, com o que era só delas, e entrega as habilidades iniciais às fichas.
     * A que ainda tiver ficha sem troca prevista fica. Devolve quantas classes saíram.
     */
    @Transactional
    public int retirarClassesComuns(Long jogoId) {
        // Sem as de raça não há para onde trocar
        entregarClasses(jogoId);
        if (jogoRepository.marcarClassesComunsRetiradas(jogoId) == 0) {
            return 0;
        }
        Set<String> comuns = classesDeFabrica.get().stream().map(c -> chave(c.getNome())).collect(Collectors.toSet());
        List<Ficha> trocadas = trocarClasses(jogoId, comuns);
        entityManager.flush();

        // Também as que o Mestre já tinha apagado: o que era só delas sai junto
        Set<Long> saem = new HashSet<>();
        List<ClassePersonagem> apagar = new ArrayList<>();
        for (Object linha : entityManager.createNativeQuery(
                        "select id, nome from classes_personagem where jogo_id = ?1", Object[].class)
                .setParameter(1, jogoId).getResultList()) {
            Object[] campos = (Object[]) linha;
            if (!comuns.contains(chave((String) campos[1]))) {
                continue;
            }
            Long id = ((Number) campos[0]).longValue();
            long comFicha = entityManager.createQuery(
                            "select count(f) from Ficha f where f.classe.id = :classe and f.deletedAt is null",
                            Long.class)
                    .setParameter("classe", id).getSingleResult();
            if (comFicha > 0) {
                log.warn("Jogo {}: classe '{}' fica: {} ficha(s) sem troca prevista", jogoId, campos[1], comFicha);
            } else {
                saem.add(id);
            }
        }
        classesAtivas(jogoId).stream().filter(c -> saem.contains(c.getId())).forEach(apagar::add);

        int habilidadesFora = retirarHabilidadesSoDelas(jogoId, saem);
        int itensFora = retirarItensSoDelas(jogoId, comuns, saem);
        for (Long id : saem) {
            apagar("raca_classes_permitidas", "classe_id", id);
            apagar("vantagem_pre_requisitos", "classe_id", id);
            apagar("aptidao_requisitos", "classe_id", id);
        }
        apagar.forEach(ClassePersonagem::delete);
        entityManager.flush();
        entityManager.clear();

        int baixadas = baixarIniciais(jogoId);
        int novas = criarIniciaisNovas(jogoId);
        entityManager.flush();

        recalculoFichas.recalcular(jogoId);
        // O recálculo pula a ficha morta ou abandonada, mas a classe dela também mudou
        trocadas.stream().map(Ficha::getId).forEach(fichas.getObject()::recalcularFicha);
        for (Ficha ficha : fichaRepository.findByJogoId(jogoId)) {
            if (ficha.getDeletedAt() == null && ficha.getStatus() != FichaStatus.MORTA
                    && ficha.getStatus() != FichaStatus.ABANDONADA) {
                progressao.aoAlcancar(ficha, 0, Objects.requireNonNullElse(ficha.getNivel(), 1));
            }
        }
        eventos.regras(jogoId);
        log.info("Jogo {}: fichas trocadas {}; saíram {} classe(s), {} habilidade(s) e {} item(ns); ficaram {} "
                        + "classe(s) comum(ns); habilidades que viraram iniciais {}, novas {}", jogoId, trocadas.size(),
                apagar.size(), habilidadesFora, itensFora,
                classesAtivas(jogoId).stream().filter(c -> comuns.contains(chave(c.getNome()))).count(),
                baixadas, novas);
        return apagar.size();
    }

    /**
     * Passa a pedir atributo o item pronto cujo nível e requisitos ainda são os de fábrica; o que o Mestre
     * mudou e o jogo sem o atributo ficam. Não toca no inventário: o equipado continua equipado.
     * Devolve quantos mudaram.
     */
    @Transactional
    public int trocarNivelPorAtributo(Long jogoId) {
        if (jogoRepository.marcarItensPorAtributo(jogoId) == 0) {
            return 0;
        }
        Map<String, CatalogoPadraoDeItens.ItemPorNivel> antes = CatalogoPadraoDeItens.itensPorNivel().stream()
                .collect(Collectors.toMap(i -> chave(i.nome()), i -> i));
        Map<String, ItemConfigDefault> agora = itensDeFabrica.getItens().stream()
                .collect(Collectors.toMap(i -> chave(i.nome()), i -> i));
        Set<String> siglas = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(AtributoConfig::getAbreviacao).collect(Collectors.toSet());

        Map<String, CatalogoPadraoDeItens.ItemDaPrimeiraVersao> primeira = CatalogoPadraoDeItens
                .itensDaPrimeiraVersao().stream().collect(Collectors.toMap(i -> chave(i.nome()), i -> i));

        int mudados = 0;
        for (ItemConfig item : itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId)) {
            var velho = primeira.get(chave(item.getNome()));
            if (velho != null && item.getNivelMinimo() == velho.nivelMinimo() && item.getRequisitos().isEmpty()) {
                if (velho.alvo() == null || siglas.contains(velho.alvo())) {
                    if (velho.alvo() != null) {
                        item.getRequisitos().add(ItemRequisito.builder().itemConfig(item)
                                .tipo(TipoRequisito.ATRIBUTO).alvo(velho.alvo()).valorMinimo(velho.nivelMinimo()).build());
                    }
                    item.setNivelMinimo(1);
                    mudados++;
                }
                continue;
            }
            var original = antes.get(chave(item.getNome()));
            if (original == null || item.getNivelMinimo() != original.nivelMinimo() || !item.getRequisitos().stream()
                    .map(r -> linha(r.getTipo(), r.getAlvo(), r.getValorMinimo())).sorted().toList()
                    .equals(original.requisitos().stream()
                            .map(r -> linha(r.tipo(), r.alvo(), r.valorMinimo())).sorted().toList())) {
                continue;
            }
            ItemConfigDefault novo = agora.get(chave(item.getNome()));
            if (novo.requisitos().stream()
                    .anyMatch(r -> r.tipo() == TipoRequisito.ATRIBUTO && !siglas.contains(r.alvo()))) {
                continue;
            }
            item.setNivelMinimo(novo.nivelMinimo());
            item.getRequisitos().clear();
            novo.requisitos().forEach(r -> item.getRequisitos().add(ItemRequisito.builder()
                    .itemConfig(item).tipo(r.tipo()).alvo(r.alvo()).valorMinimo(r.valorMinimo()).build()));
            mudados++;
        }
        if (mudados > 0) {
            eventos.regras(jogoId);
        }
        return mudados;
    }

    /** Pela classe e a raça da ficha, em qualquer status. Itens, vantagens e habilidades ficam. */
    private List<Ficha> trocarClasses(Long jogoId, Set<String> comuns) {
        Map<String, ClassePersonagem> doJogo = classesAtivas(jogoId).stream()
                .collect(Collectors.toMap(c -> chave(c.getNome()), c -> c, (a, b) -> a));
        List<Ficha> trocadas = new ArrayList<>();
        for (Ficha ficha : fichaRepository.findByJogoId(jogoId)) {
            if (ficha.getDeletedAt() != null || ficha.getClasse() == null || ficha.getRaca() == null
                    || !comuns.contains(chave(ficha.getClasse().getNome()))) {
                continue;
            }
            String destino = TROCAS.get(new Troca(chave(ficha.getClasse().getNome()),
                    chave(ficha.getRaca().getNome())));
            ClassePersonagem nova = destino == null ? null : doJogo.get(chave(destino));
            if (nova == null) {
                continue;
            }
            ficha.setClasse(nova);
            fichaAptidaoRepository.findByFichaId(ficha.getId()).forEach(a -> a.setClasse(0));
            trocadas.add(ficha);
        }
        return trocadas;
    }

    private int retirarHabilidadesSoDelas(Long jogoId, Set<Long> saem) {
        List<HabilidadeConfig> doJogo = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        Map<Long, HabilidadeConfig> porId = doJogo.stream()
                .collect(Collectors.toMap(HabilidadeConfig::getId, h -> h));
        Set<Long> emUso = new HashSet<>(entityManager.createQuery(
                        "select f.habilidadeConfig.id from FichaHabilidade f where f.habilidadeConfig.jogo.id = :jogo "
                                + "and f.ficha.deletedAt is null", Long.class)
                .setParameter("jogo", jogoId).getResultList());
        Map<Long, HabilidadeConfig> fora = new LinkedHashMap<>();
        doJogo.stream()
                .filter(h -> !h.getClasseIds().isEmpty() && saem.containsAll(h.getClasseIds())
                        && !emUso.contains(h.getId()))
                .forEach(h -> fora.put(h.getId(), h));
        // O que fica e evoluiu de outra segura a corrente inteira
        for (HabilidadeConfig fica : doJogo.stream().filter(h -> !fora.containsKey(h.getId())).toList()) {
            Set<Long> vistas = new HashSet<>();
            for (HabilidadeConfig a = anterior(fica, porId); a != null && vistas.add(a.getId());
                    a = anterior(a, porId)) {
                fora.remove(a.getId());
            }
        }
        fora.values().forEach(HabilidadeConfig::delete);
        return fora.size();
    }

    /** Os de requisito de classe só das que saem e que nenhuma ficha tem. */
    private int retirarItensSoDelas(Long jogoId, Set<String> comuns, Set<Long> saem) {
        if (saem.isEmpty()) {
            return 0;
        }
        Set<String> ficaram = classesAtivas(jogoId).stream().filter(c -> !saem.contains(c.getId()))
                .map(c -> chave(c.getNome())).collect(Collectors.toSet());
        Set<String> nomesQueSaem = comuns.stream().filter(c -> !ficaram.contains(c)).collect(Collectors.toSet());
        Set<Long> emUso = new HashSet<>(entityManager.createQuery(
                        "select f.itemConfig.id from FichaItem f where f.itemConfig.jogo.id = :jogo "
                                + "and f.ficha.deletedAt is null", Long.class)
                .setParameter("jogo", jogoId).getResultList());
        List<ItemConfig> fora = entityManager.createQuery(
                        "select distinct i from ItemConfig i join fetch i.requisitos where i.jogo.id = :jogo",
                        ItemConfig.class)
                .setParameter("jogo", jogoId).getResultList().stream()
                .filter(i -> !emUso.contains(i.getId()))
                .filter(i -> {
                    List<String> classes = i.getRequisitos().stream()
                            .filter(r -> r.getTipo() == TipoRequisito.CLASSE && r.getAlvo() != null)
                            .map(r -> chave(r.getAlvo().strip())).toList();
                    return !classes.isEmpty() && nomesQueSaem.containsAll(classes);
                })
                .toList();
        for (ItemConfig item : fora) {
            apagar("classe_equipamentos_iniciais", "item_config_id", item.getId());
            apagar("raca_equipamentos_iniciais", "item_config_id", item.getId());
            apagar("kit_item", "item_config_id", item.getId());
            item.delete();
        }
        return fora.size();
    }

    /** Só a que está igual à de fábrica e ainda no nível 3. */
    private int baixarIniciais(Long jogoId) {
        Map<String, DefaultHabilidadesProvider.Habilidade> prontas = habilidadesProntas.get().stream()
                .filter(p -> VIRARAM_INICIAIS.contains(p.nome()))
                .collect(Collectors.toMap(p -> chave(p.nome()), p -> p));
        Map<Long, String> classes = classesAtivas(jogoId).stream()
                .collect(Collectors.toMap(ClassePersonagem::getId, c -> chave(c.getNome())));
        List<HabilidadeConfig> iguais = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(h -> {
                    var pronta = prontas.get(chave(h.getNome()));
                    return pronta != null && Objects.equals(h.getNivelMinimo(), 3) && h.getEvoluiDe() == null
                            && mesmoTexto(h, pronta, classes);
                })
                .toList();
        iguais.forEach(h -> h.setNivelMinimo(1));
        return iguais.size();
    }

    private static boolean mesmoTexto(HabilidadeConfig h, DefaultHabilidadesProvider.Habilidade pronta,
                                      Map<Long, String> classes) {
        return h.getNome().equals(pronta.nome())
                && Objects.equals(h.getDescricao(), pronta.descricao())
                && Objects.equals(h.getDanoEfeito(), pronta.danoEfeito())
                && Objects.equals(HabilidadeConfigService.semZero(h.getCustoEssencia()),
                        HabilidadeConfigService.semZero(pronta.custoEssencia()))
                && Tags.limpar(h.getTags()).equals(Tags.limpar(pronta.tags()))
                && h.getClasseIds().stream().map(classes::get).collect(Collectors.toSet())
                        .equals(pronta.classes().stream().map(ConteudoProntoService::chave)
                                .collect(Collectors.toSet()));
    }

    private int criarIniciaisNovas(Long jogoId) {
        if (INICIAIS_NOVAS.isEmpty()) {
            return 0;
        }
        Jogo jogo = jogoRepository.findById(jogoId).orElseThrow();
        int ordem = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .mapToInt(HabilidadeConfig::getOrdemExibicao).max().orElse(0);
        int criadas = 0;
        for (HabilidadeConfig nova : habilidades.padraoQueFalta(jogo, classesAtivas(jogoId))) {
            if (INICIAIS_NOVAS.contains(nova.getNome())) {
                nova.setOrdemExibicao(++ordem);
                habilidades.criar(nova);
                criadas++;
            }
        }
        return criadas;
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
