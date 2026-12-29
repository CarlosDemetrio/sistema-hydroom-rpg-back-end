package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.function.Supplier;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.*;
import java.util.function.Function;

/** Diz por que a ficha ainda não pode usar um item. Lista vazia: atende. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AvaliadorRequisitosItem {

    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaBonusRepository fichaBonusRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final VisibilidadeDeVantagens visibilidade;
    private final FichaRenascimentoRepository renascimentoRepository;
    private final ConfiguracaoNivelRepository nivelRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final FichaRepository fichaRepository;
    private final ItensQueDao itensQueDao;
    private final FichaCalculationService calculo;
    private final FichaCondicaoRepository fichaCondicaoRepository;

    static final String REQUISITO_SECRETO = "Tem um requisito que só o Mestre conhece";

    public int nivelQueVale(Long fichaId) {
        return nivelQueVale(fichaRepository.findById(fichaId).orElseThrow());
    }

    /** Quem renasceu cumpre o nível do item pelo maior já alcançado, se o jogo quiser. */
    private int nivelQueVale(Ficha ficha) {
        int atual = Objects.requireNonNullElse(ficha.getNivel(), 1);
        int ciclos = Objects.requireNonNullElse(ficha.getRenascimentos(), 0)
                + Objects.requireNonNullElse(ficha.getAscensoes(), 0);
        Long jogoId = ficha.getJogo().getId();
        if (ciclos == 0 || !partesDoJogoService.doJogo(jogoId).renascidoCumpreNivelDoItem()) {
            return atual;
        }
        int ultimo = nivelRepository.findByJogoIdOrderByNivel(jogoId).stream()
                .mapToInt(NivelConfig::getNivel).max().orElse(1);
        int alcancado = renascimentoRepository.findByFichaIdOrderByIdDesc(ficha.getId()).stream()
                .filter(a -> a.getDesfeitoEm() == null)
                .mapToInt(a -> !Boolean.TRUE.equals(a.getInformado()) ? a.getNivelAntes()
                        : Objects.requireNonNullElse(a.getNivelDosCiclos(), ultimo))
                // Só o número anotado, sem registro: vale a tabela inteira
                .max().orElse(ultimo);
        return Math.max(atual, alcancado);
    }

    public List<String> motivos(ItemConfig item, Ficha ficha) {
        return situacao(ficha, List.of()).motivos(item);
    }

    /**
     * Lê a ficha uma vez, para avaliar vários itens.
     *
     * @param desconsiderar itens equipados cujos bônus diretos não contam, para um item não se
     *                      habilitar com o próprio bônus
     */
    public Situacao situacao(Ficha ficha, List<FichaItem> desconsiderar) {
        Long fichaId = ficha.getId();
        Long jogoId = ficha.getJogo().getId();

        Map<Long, Integer> atributoDosItens = new HashMap<>();
        Map<Long, Integer> bonusDosItens = new HashMap<>();
        Map<Long, Integer> aptidaoDosItens = new HashMap<>();
        for (FichaItem item : desconsiderar) {
            if (!item.isEquipado() || item.getItemConfig() == null) {
                continue;
            }
            for (ItemEfeito efeito : item.getItemConfig().getEfeitos()) {
                int valor = Objects.requireNonNullElse(efeito.getValorFixo(), 0);
                switch (efeito.getTipoEfeito()) {
                    case BONUS_ATRIBUTO -> somar(atributoDosItens, efeito.getAtributoAlvo(), AtributoConfig::getId, valor);
                    case BONUS_DERIVADO -> somar(bonusDosItens, efeito.getBonusAlvo(), BonusConfig::getId, valor);
                    case BONUS_APTIDAO -> somar(aptidaoDosItens, efeito.getAptidaoAlvo(), AptidaoConfig::getId, valor);
                    default -> { }
                }
            }
        }

        List<FichaAtributo> atributosDaFicha = fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
        Map<Long, Integer> niveis = new HashMap<>();
        fichaVantagemRepository.findByFichaIdWithConfig(fichaId)
                .forEach(v -> niveis.put(v.getVantagemConfig().getId(), v.getNivelAtual()));
        // Nem com o que ele empresta: a vantagem e a condição que só ele dá também saem da conta
        Set<Long> equipados = desconsiderar.stream().filter(FichaItem::isEquipado).map(FichaItem::getId)
                .collect(Collectors.toSet());
        if (!equipados.isEmpty()) {
            descontarVantagens(ficha, equipados, niveis, atributosDaFicha,
                    atributoDosItens, bonusDosItens, aptidaoDosItens);
            descontarCondicoes(fichaId, equipados, atributoDosItens, bonusDosItens, aptidaoDosItens);
        }

        Map<String, Total> atributos = new HashMap<>();
        for (FichaAtributo a : atributosDaFicha) {
            AtributoConfig config = a.getAtributoConfig();
            Total total = new Total(config.getNome(),
                    a.getTotal() - atributoDosItens.getOrDefault(config.getId(), 0));
            registrar(atributos, total, config.getAbreviacao(), config.getNome());
        }
        Map<String, Total> bonus = new HashMap<>();
        for (FichaBonus b : fichaBonusRepository.findByFichaIdWithConfig(fichaId)) {
            BonusConfig config = b.getBonusConfig();
            Total total = new Total(config.getNome(), b.getTotal() - bonusDosItens.getOrDefault(config.getId(), 0));
            registrar(bonus, total, config.getSigla(), config.getNome());
        }
        Map<String, Total> aptidoes = new HashMap<>();
        for (FichaAptidao a : fichaAptidaoRepository.findByFichaIdWithConfig(fichaId)) {
            AptidaoConfig config = a.getAptidaoConfig();
            Total total = new Total(config.getNome(),
                    a.getTotal() - aptidaoDosItens.getOrDefault(config.getId(), 0));
            registrar(aptidoes, total, config.getNome());
        }

        Map<String, Total> vantagens = new HashMap<>();
        for (VantagemConfig v : vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId)) {
            registrar(vantagens, new Total(v.getNome(), niveis.getOrDefault(v.getId(), 0)), v.getSigla(), v.getNome());
        }

        List<ClassePersonagem> classes = classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        List<Raca> racas = racaRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        // Pelo id: a referência da ficha a uma classe ou raça excluída não pode ser carregada
        Long classeId = ficha.getClasse() == null ? null : ficha.getClasse().getId();
        Long racaId = ficha.getRaca() == null ? null : ficha.getRaca().getId();

        return new Situacao(
                nivelQueVale(ficha), Objects.requireNonNullElse(ficha.getNivel(), 1),
                atributos, bonus, aptidoes, vantagens, visibilidade.adiada(jogoId),
                nomes(classes, ClassePersonagem::getNome),
                nomes(racas, Raca::getNome),
                classes.stream().filter(c -> c.getId().equals(classeId))
                        .map(ClassePersonagem::getNome).findFirst().orElse(null),
                racas.stream().filter(r -> r.getId().equals(racaId))
                        .map(Raca::getNome).findFirst().orElse(null));
    }

    private void descontarVantagens(Ficha ficha, Set<Long> semEstes, Map<Long, Integer> comprados,
                                    List<FichaAtributo> atributos, Map<Long, Integer> atributoDosItens,
                                    Map<Long, Integer> bonusDosItens, Map<Long, Integer> aptidaoDosItens) {
        Map<Long, ItensQueDao.Vantagem> emprestadas = itensQueDao.vantagens(ficha.getId());
        if (emprestadas.isEmpty()) {
            return;
        }
        Map<Long, ItensQueDao.Vantagem> semEles = itensQueDao.vantagens(ficha.getId(), semEstes);
        emprestadas.forEach((id, emprestada) -> {
            int comprado = comprados.getOrDefault(id, 0);
            int com = Math.max(comprado, emprestada.nivel());
            int sem = semEles.containsKey(id) ? Math.max(comprado, semEles.get(id).nivel()) : comprado;
            if (com <= sem) {
                return;
            }
            for (VantagemEfeito efeito : emprestada.config().getEfeitos()) {
                if (efeito.getDeletedAt() != null) {
                    continue;
                }
                int valor = calculo.contribuicaoDe(efeito, com, ficha, atributos)
                        - calculo.contribuicaoDe(efeito, sem, ficha, atributos);
                switch (efeito.getTipoEfeito()) {
                    case BONUS_ATRIBUTO -> somar(atributoDosItens, efeito.getAtributoAlvo(), AtributoConfig::getId, valor);
                    case BONUS_APTIDAO -> somar(aptidaoDosItens, efeito.getAptidaoAlvo(), AptidaoConfig::getId, valor);
                    case BONUS_DERIVADO -> somar(bonusDosItens, efeito.getBonusAlvo(), BonusConfig::getId, valor);
                    case FORMULA_CUSTOMIZADA -> {
                        somar(atributoDosItens, efeito.getAtributoAlvo(), AtributoConfig::getId, valor);
                        somar(bonusDosItens, efeito.getBonusAlvo(), BonusConfig::getId, valor);
                    }
                    default -> { }
                }
            }
        });
    }

    private void descontarCondicoes(Long fichaId, Set<Long> semEstes, Map<Long, Integer> atributoDosItens,
                                    Map<Long, Integer> bonusDosItens, Map<Long, Integer> aptidaoDosItens) {
        List<ItensQueDao.Condicao> emprestadas = itensQueDao.condicoes(fichaId);
        if (emprestadas.isEmpty()) {
            return;
        }
        // Continua valendo a que outro item dá ou que foi posta à mão
        Set<Long> ficam = Stream.concat(
                        itensQueDao.condicoes(fichaId, semEstes).stream().map(c -> c.condicao().getId()),
                        fichaCondicaoRepository.daFicha(fichaId).stream().map(c -> c.getCondicao().getId()))
                .collect(Collectors.toSet());
        emprestadas.stream()
                .map(ItensQueDao.Condicao::condicao)
                .filter(c -> !ficam.contains(c.getId()))
                .flatMap(c -> c.getEfeitos().stream())
                .forEach(e -> {
                    Map<Long, Integer> mapa = switch (e.getAlvo()) {
                        case ATRIBUTO -> atributoDosItens;
                        case BONUS -> bonusDosItens;
                        case APTIDAO -> aptidaoDosItens;
                        case VIDA, ESSENCIA, AMEACA -> null;
                    };
                    if (mapa != null) {
                        mapa.merge(e.getAlvoConfigId(), e.getValor(), Integer::sum);
                    }
                });
    }

    private static <T> void somar(Map<Long, Integer> mapa, T alvo, Function<T, Long> id, int valor) {
        if (alvo != null) {
            mapa.merge(id.apply(alvo), valor, Integer::sum);
        }
    }

    private static void registrar(Map<String, Total> mapa, Total total, String... chaves) {
        for (String chave : chaves) {
            if (chave != null) {
                mapa.putIfAbsent(normalizar(chave), total);
            }
        }
    }

    private static <T> Set<String> nomes(List<T> configs, Function<T, String> nome) {
        Set<String> nomes = new HashSet<>();
        configs.forEach(c -> nomes.add(normalizar(nome.apply(c))));
        return nomes;
    }

    static String normalizar(String texto) {
        return texto == null ? "" : Normalizer.normalize(texto.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private record Total(String nome, int valor) {}

    /** Retrato da ficha: não muda com recálculos feitos depois. */
    public static final class Situacao {

        private final int nivel;
        private final int nivelAtual;
        private final Map<String, Total> atributos;
        private final Map<String, Total> bonus;
        private final Map<String, Total> aptidoes;
        private final Map<String, Total> vantagens;
        private final Supplier<VisibilidadeDeVantagens.Visao> visao;
        private final Set<String> classes;
        private final Set<String> racas;
        private final String classe;
        private final String raca;

        private Situacao(int nivel, int nivelAtual, Map<String, Total> atributos, Map<String, Total> bonus,
                         Map<String, Total> aptidoes, Map<String, Total> vantagens,
                         Supplier<VisibilidadeDeVantagens.Visao> visao,
                         Set<String> classes, Set<String> racas, String classe, String raca) {
            this.nivel = nivel;
            this.nivelAtual = nivelAtual;
            this.atributos = atributos;
            this.bonus = bonus;
            this.aptidoes = aptidoes;
            this.vantagens = vantagens;
            this.visao = visao;
            this.classes = classes;
            this.racas = racas;
            this.classe = classe;
            this.raca = raca;
        }

        public List<String> motivos(ItemConfig item) {
            Set<String> motivos = new LinkedHashSet<>();
            exigirNivel(item.getNivelMinimo(), motivos);
            List<String> classesAceitas = new ArrayList<>();
            List<String> racasAceitas = new ArrayList<>();
            for (ItemRequisito requisito : item.getRequisitos()) {
                String alvo = requisito.getAlvo();
                int minimo = Objects.requireNonNullElse(requisito.getValorMinimo(), 1);
                switch (requisito.getTipo()) {
                    case NIVEL -> exigirNivel(minimo, motivos);
                    case ATRIBUTO -> exigir(atributos, alvo, minimo, true, motivos);
                    case BONUS -> exigir(bonus, alvo, minimo, true, motivos);
                    case APTIDAO -> exigir(aptidoes, alvo, minimo, true, motivos);
                    case VANTAGEM -> exigirVantagem(alvo, minimo, motivos);
                    case CLASSE -> classesAceitas.add(alvo);
                    case RACA -> racasAceitas.add(alvo);
                }
            }
            exigirUmDe(TipoRequisito.CLASSE, classesAceitas, classes, classe, motivos);
            exigirUmDe(TipoRequisito.RACA, racasAceitas, racas, raca, motivos);
            return List.copyOf(motivos);
        }

        /** Não atendido por uma vantagem escondida: o motivo não diz qual. */
        private void exigirVantagem(String alvo, int minimo, Set<String> motivos) {
            Total total = vantagens.get(normalizar(alvo));
            if (total != null && total.valor() >= minimo) {
                return;
            }
            if (visao.get().veNomeada(alvo)) {
                exigir(vantagens, alvo, minimo, false, motivos);
            } else {
                motivos.add(REQUISITO_SECRETO);
            }
        }

        private void exigirNivel(int minimo, Set<String> motivos) {
            if (minimo > nivel) {
                motivos.add("Precisa do nível " + minimo + ". Você está no " + nivelAtual + ".");
            }
        }

        private static void exigir(Map<String, Total> totais, String alvo, int minimo, boolean sempreComValor,
                                   Set<String> motivos) {
            Total total = totais.get(normalizar(alvo));
            if (total == null) {
                motivos.add(naoReconhecido(alvo));
            } else if (total.valor() < minimo) {
                motivos.add("Precisa de " + total.nome() + (sempreComValor || minimo > 1
                        ? " " + minimo + ". Você tem " + total.valor() + "." : ""));
            }
        }

        /** Vários alvos do mesmo tipo são alternativas: basta um. */
        private static void exigirUmDe(TipoRequisito tipo, List<String> aceitos, Set<String> doJogo, String daFicha,
                                       Set<String> motivos) {
            if (aceitos.isEmpty() || daFicha != null
                    && aceitos.stream().anyMatch(a -> normalizar(a).equals(normalizar(daFicha)))) {
                return;
            }
            List<String> conhecidos = aceitos.stream().filter(a -> doJogo.contains(normalizar(a))).toList();
            aceitos.stream().filter(a -> !conhecidos.contains(a)).forEach(a -> motivos.add(naoReconhecido(a)));
            if (!conhecidos.isEmpty()) {
                String que = tipo == TipoRequisito.CLASSE ? "classe" : "raça";
                motivos.add("Só para a " + que + " " + String.join(" ou ", conhecidos) + ". "
                        + (daFicha == null ? "Você não tem " + que : "Você é " + daFicha) + ".");
            }
        }

        private static String naoReconhecido(String alvo) {
            return "Requisito não reconhecido: " + Objects.requireNonNullElse(alvo, "(sem alvo)")
                    + ". Fale com o Mestre.";
        }
    }
}
