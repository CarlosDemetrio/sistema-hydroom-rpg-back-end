package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * O que os itens equipados emprestam a uma ficha, e o único lugar com essa regra. Só lê: nada do emprestado é
 * gravado, então tirar o item basta para sumir.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ItensQueDao {

    static final String VEM_DO_ITEM = "Isso vem do item. Desequipe para tirar.";

    private static final Comparator<VantagemConfig> ORDEM_NA_FICHA = Comparator
            .comparing(VantagemConfig::getOrdemExibicao, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(VantagemConfig::getNome);

    /** Os efeitos do item do catálogo e o que o Mestre deu só ao exemplar. */
    private static final List<String> DE_ONDE_VEM = List.of("join i.itemConfig c join c.efeitos e", "join i.dadivas e");

    private final PartesDoJogoService partesDoJogoService;
    private final CondicaoConfigRepository condicaoRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /** A vantagem emprestada: o maior nível entre os itens, já no máximo dela, e os nomes deles. */
    public record Vantagem(VantagemConfig config, int nivel, List<String> itens) {}

    /** A condição emprestada, uma vez só, com os nomes dos itens. */
    public record Condicao(CondicaoConfig condicao, List<String> itens) {}

    /**
     * O que um item equipado está dando. {@code origem} é o id do efeito do catálogo ou, no exemplar, o da
     * linha dele.
     */
    record Concessao(Long fichaId, Long itemNaFicha, String item, Dadiva dadiva, long origem, boolean doExemplar) {}

    /** O que vem de item tem id negativo: não há linha para subir, baixar, editar ou tirar. */
    public static void recusarSeVemDoItem(Long id) {
        if (id != null && id < 0) {
            throw new ValidationException(VEM_DO_ITEM);
        }
    }

    /** Por id da vantagem, na ordem em que a ficha as lista. Vazio quando nenhum item dá. */
    public Map<Long, Vantagem> vantagens(Long fichaId) {
        return vantagens(fichaId, Set.of());
    }

    /** O mesmo, sem contar os itens da ficha em {@code semEstes}. */
    Map<Long, Vantagem> vantagens(Long fichaId, Set<Long> semEstes) {
        Map<Long, List<Concessao>> porVantagem = concessoes(fichaId, TipoItemEfeito.DA_VANTAGEM, semEstes).stream()
                .filter(c -> c.dadiva().getVantagemAlvo() != null)
                .collect(Collectors.groupingBy(c -> c.dadiva().getVantagemAlvo().getId()));
        if (porVantagem.isEmpty()) {
            return Map.of();
        }
        // Numa consulta só, com os efeitos: o cálculo não vai ao banco por vantagem
        List<VantagemConfig> configs = entityManager.createQuery("""
                        select distinct v from VantagemConfig v
                        left join fetch v.categoriaVantagem
                        left join fetch v.efeitos e
                        left join fetch e.atributoAlvo
                        left join fetch e.aptidaoAlvo
                        left join fetch e.bonusAlvo
                        left join fetch e.membroAlvo
                        where v.id in :ids""", VantagemConfig.class)
                .setParameter("ids", porVantagem.keySet())
                .getResultList();
        Map<Long, Vantagem> vantagens = new LinkedHashMap<>();
        configs.stream()
                .filter(v -> v.getTipoVantagem() != TipoVantagem.TITULO)
                .sorted(ORDEM_NA_FICHA)
                .forEach(v -> {
                    List<Concessao> dela = porVantagem.get(v.getId());
                    int nivel = dela.stream()
                            .mapToInt(c -> Objects.requireNonNullElse(c.dadiva().getVantagemNivel(), 1))
                            .max().orElse(1);
                    vantagens.put(v.getId(), new Vantagem(v, Math.max(1, Math.min(nivel, v.getNivelMaximo())),
                            nomes(dela)));
                });
        return vantagens;
    }

    /**
     * As vantagens que valem: as gravadas, com as que os itens dão ou elevam. A elevada e a emprestada são
     * cópias fora do banco, que nunca se salvam. Sem item desse tipo, devolve a própria lista.
     */
    public List<FichaVantagem> valendo(Long fichaId, List<FichaVantagem> gravadas) {
        Map<Long, Vantagem> dosItens = new LinkedHashMap<>(vantagens(fichaId));
        if (dosItens.isEmpty()) {
            return gravadas;
        }
        List<FichaVantagem> valendo = new ArrayList<>(gravadas.size() + dosItens.size());
        for (FichaVantagem gravada : gravadas) {
            Vantagem doItem = dosItens.remove(gravada.getVantagemConfig().getId());
            valendo.add(doItem == null || doItem.nivel() <= gravada.getNivelAtual()
                    ? gravada : elevada(gravada, doItem));
        }
        Ficha ficha = entityManager.getReference(Ficha.class, fichaId);
        for (Vantagem doItem : dosItens.values()) {
            int posicao = 0;
            while (posicao < valendo.size()
                    && ORDEM_NA_FICHA.compare(valendo.get(posicao).getVantagemConfig(), doItem.config()) <= 0) {
                posicao++;
            }
            valendo.add(posicao, emprestada(ficha, doItem));
        }
        return valendo;
    }

    public List<Condicao> condicoes(Long fichaId) {
        return condicoes(fichaId, Set.of());
    }

    List<Condicao> condicoes(Long fichaId, Set<Long> semEstes) {
        List<Concessao> concessoes = concessoes(fichaId, TipoItemEfeito.DA_CONDICAO, semEstes);
        return emCondicoes(concessoes, condicoesDadas(concessoes));
    }

    /** Por ficha, as de todos os personagens do jogo nos status pedidos, numa consulta só dos itens. */
    public Map<Long, List<Condicao>> condicoesDoJogo(Long jogoId, Collection<FichaStatus> status) {
        List<Object[]> linhas = new ArrayList<>();
        for (String dado : DE_ONDE_VEM) {
            linhas.addAll(entityManager.createQuery("select i, e from FichaItem i join i.ficha f " + dado
                            + " where f.jogo.id = :jogo and f.status in :status and i.equipado = true"
                            + " and e.tipoEfeito = :tipo order by f.id, i.id, e.id", Object[].class)
                    .setParameter("jogo", jogoId)
                    .setParameter("status", status)
                    .setParameter("tipo", TipoItemEfeito.DA_CONDICAO)
                    .getResultList());
        }
        List<Concessao> concessoes = valendo(linhas, TipoItemEfeito.DA_CONDICAO, Set.of());
        Map<Long, CondicaoConfig> dadas = condicoesDadas(concessoes);
        Map<Long, List<Condicao>> porFicha = new LinkedHashMap<>();
        concessoes.stream()
                .collect(Collectors.groupingBy(Concessao::fichaId, LinkedHashMap::new, Collectors.toList()))
                .forEach((fichaId, dela) -> porFicha.put(fichaId, emCondicoes(dela, dadas)));
        return porFicha;
    }

    private Map<Long, CondicaoConfig> condicoesDadas(List<Concessao> concessoes) {
        Set<Long> ids = concessoes.stream()
                .map(c -> c.dadiva().getCondicaoAlvo())
                .filter(Objects::nonNull)
                .map(CondicaoConfig::getId)
                .collect(Collectors.toSet());
        return ids.isEmpty() ? Map.of() : condicaoRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(CondicaoConfig::getId, c -> c));
    }

    private static List<Condicao> emCondicoes(List<Concessao> concessoes, Map<Long, CondicaoConfig> dadas) {
        return concessoes.stream()
                .filter(c -> c.dadiva().getCondicaoAlvo() != null)
                .collect(Collectors.groupingBy(c -> c.dadiva().getCondicaoAlvo().getId(),
                        LinkedHashMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(e -> new Condicao(dadas.get(e.getKey()), nomes(e.getValue())))
                .toList();
    }

    /**
     * As habilidades da ficha com as dos itens. A que já está gravada não repete a linha, só diz os itens; a
     * que só vem de item é montada fora do banco, com id negativo, e nunca se salva.
     */
    public List<FichaHabilidade> habilidades(Long fichaId, List<FichaHabilidade> gravadas) {
        Map<Long, FichaHabilidade> dosItens = dosItens(fichaId);
        // Sempre gravado: a linha pode ter sido lida antes com outro item equipado
        gravadas.forEach(h -> h.setPelosItens(List.of()));
        if (dosItens.isEmpty()) {
            return gravadas;
        }
        for (FichaHabilidade gravada : gravadas) {
            if (gravada.getHabilidadeConfig() != null) {
                FichaHabilidade doItem = dosItens.remove(idDaLista(gravada.getHabilidadeConfig().getId()));
                if (doItem != null) {
                    gravada.setPelosItens(doItem.getPelosItens());
                }
            }
        }
        List<FichaHabilidade> todas = new ArrayList<>(gravadas);
        todas.addAll(dosItens.values());
        return todas;
    }

    /** A habilidade de id negativo, se algum item equipado ainda a dá. */
    public Optional<FichaHabilidade> habilidadeDoItem(Long fichaId, Long id) {
        return Optional.ofNullable(dosItens(fichaId).get(id));
    }

    private Map<Long, FichaHabilidade> dosItens(Long fichaId) {
        List<Concessao> concessoes = concessoes(fichaId, TipoItemEfeito.DA_HABILIDADE, Set.of());
        if (concessoes.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Map<Long, List<Concessao>> porId = new LinkedHashMap<>();
        for (Concessao concessao : concessoes) {
            Dadiva dadiva = concessao.dadiva();
            Long id = dadiva.getHabilidadeAlvo() != null ? idDaLista(dadiva.getHabilidadeAlvo().getId())
                    : idProprio(concessao);
            porId.computeIfAbsent(id, chave -> new ArrayList<>()).add(concessao);
        }
        Ficha ficha = entityManager.find(Ficha.class, fichaId);
        Map<Long, FichaHabilidade> dosItens = new LinkedHashMap<>();
        porId.forEach((id, dela) -> {
            Dadiva dadiva = dela.getFirst().dadiva();
            boolean daLista = dadiva.getHabilidadeAlvo() != null;
            dosItens.put(id, FichaHabilidade.builder()
                    .id(id)
                    .ficha(ficha)
                    .habilidadeConfig(dadiva.getHabilidadeAlvo())
                    .nome(daLista ? null : dadiva.getHabilidadeNome())
                    .danoEfeito(daLista ? null : dadiva.getHabilidadeDano())
                    .descricao(daLista ? null : dadiva.getHabilidadeDescricao())
                    .custoEssencia(daLista ? null : dadiva.getHabilidadeCusto())
                    .pelosItens(nomes(dela))
                    .build());
        });
        return dosItens;
    }

    /**
     * Id estável e negativo do que não está gravado: -(id * 4 + k), k = 0 da lista, 1 escrita no item do
     * catálogo, 2 escrita no exemplar.
     */
    private static long idDaLista(long habilidadeConfigId) {
        return -(habilidadeConfigId * 4);
    }

    private static long idProprio(Concessao concessao) {
        return -(concessao.origem() * 4 + (concessao.doExemplar() ? 2 : 1));
    }

    private static FichaVantagem elevada(FichaVantagem gravada, Vantagem doItem) {
        return FichaVantagem.builder()
                .id(gravada.getId())
                .ficha(gravada.getFicha())
                .vantagemConfig(gravada.getVantagemConfig())
                .nivelAtual(doItem.nivel())
                .nivelGravado(gravada.getNivelAtual())
                .custoPago(gravada.getCustoPago())
                .concedidoPeloMestre(gravada.getConcedidoPeloMestre())
                .origem(gravada.getOrigem())
                .pontosDevolvidos(gravada.getPontosDevolvidos())
                .revogadaPeloMestre(gravada.getRevogadaPeloMestre())
                .pelosItens(doItem.itens())
                .build();
    }

    private static FichaVantagem emprestada(Ficha ficha, Vantagem doItem) {
        return FichaVantagem.builder()
                .id(-doItem.config().getId())
                .ficha(ficha)
                .vantagemConfig(doItem.config())
                .nivelAtual(doItem.nivel())
                .custoPago(0)
                .origem(null)
                .pelosItens(doItem.itens())
                .build();
    }

    private static List<String> nomes(List<Concessao> concessoes) {
        return concessoes.stream().map(Concessao::item).distinct().toList();
    }

    /** Uma consulta no catálogo e uma nos exemplares; as partes do jogo só são lidas quando há o que conferir. */
    private List<Concessao> concessoes(Long fichaId, TipoItemEfeito tipo, Set<Long> semEstes) {
        List<Object[]> linhas = new ArrayList<>();
        for (String dado : DE_ONDE_VEM) {
            linhas.addAll(entityManager.createQuery("select i, e from FichaItem i " + dado
                            + " where i.ficha.id = :ficha and i.equipado = true and e.tipoEfeito = :tipo"
                            + " order by i.id, e.id", Object[].class)
                    .setParameter("ficha", fichaId)
                    .setParameter("tipo", tipo)
                    .getResultList());
        }
        return valendo(linhas, tipo, semEstes);
    }

    /** Tira o que a parte desligada cala e o item quebrado; do catálogo e do exemplar, na ordem dos itens. */
    private List<Concessao> valendo(List<Object[]> linhas, TipoItemEfeito tipo, Set<Long> semEstes) {
        if (linhas.isEmpty()) {
            return List.of();
        }
        PartesDoJogo partes = partesDoJogoService.doJogo(
                ((FichaItem) linhas.getFirst()[0]).getFicha().getJogo().getId());
        if (!ligado(partes, tipo)) {
            return List.of();
        }
        boolean itemQuebra = partes.ligada(ParteDoJogo.DURABILIDADE);
        List<Concessao> concessoes = new ArrayList<>(linhas.size());
        for (Object[] linha : linhas) {
            FichaItem item = (FichaItem) linha[0];
            boolean quebrado = itemQuebra && item.getDuracaoAtual() != null && item.getDuracaoAtual() == 0;
            if (!quebrado && !semEstes.contains(item.getId())) {
                concessoes.add(concessao(item, linha[1]));
            }
        }
        concessoes.sort(Comparator.comparing(Concessao::itemNaFicha));
        return concessoes;
    }

    private static Concessao concessao(FichaItem item, Object dado) {
        boolean doExemplar = dado instanceof FichaItemDadiva;
        Dadiva dadiva = doExemplar ? ((FichaItemDadiva) dado).dadivaOuVazia() : ((ItemEfeito) dado).dadivaOuVazia();
        Long origem = doExemplar ? ((FichaItemDadiva) dado).getId() : ((ItemEfeito) dado).getId();
        return new Concessao(item.getFicha().getId(), item.getId(), item.getNome(), dadiva, origem, doExemplar);
    }

    private static boolean ligado(PartesDoJogo partes, TipoItemEfeito tipo) {
        ParteDoJogo daParte = switch (tipo) {
            case DA_CONDICAO -> ParteDoJogo.CONDICOES;
            case DA_HABILIDADE -> ParteDoJogo.HABILIDADES;
            default -> null;
        };
        return partes.ligada(ParteDoJogo.ITENS_QUE_DAO) && (daParte == null || partes.ligada(daParte));
    }
}
