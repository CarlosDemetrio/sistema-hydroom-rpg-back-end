package br.com.hydroom.rpg.fichacontrolador.service;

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

    private final PartesDoJogoService partesDoJogoService;

    @PersistenceContext
    private EntityManager entityManager;

    /** A vantagem emprestada: o maior nível entre os itens, já no máximo dela, e os nomes deles. */
    public record Vantagem(VantagemConfig config, int nivel, List<String> itens) {}

    /** Um efeito de um item equipado que está valendo. */
    record Concessao(String item, ItemEfeito efeito) {}

    /** O que vem de item tem id negativo: não há linha para subir, baixar, editar ou tirar. */
    public static void recusarSeVemDoItem(Long id) {
        if (id != null && id < 0) {
            throw new ValidationException(VEM_DO_ITEM);
        }
    }

    /** Por id da vantagem, na ordem em que a ficha as lista. Vazio quando nenhum item dá. */
    public Map<Long, Vantagem> vantagens(Long fichaId) {
        Map<Long, List<Concessao>> porVantagem = concessoes(fichaId, TipoItemEfeito.DA_VANTAGEM).stream()
                .filter(c -> c.efeito().dadivaOuVazia().getVantagemAlvo() != null)
                .collect(Collectors.groupingBy(c -> c.efeito().getDadiva().getVantagemAlvo().getId()));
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
                            .mapToInt(c -> Objects.requireNonNullElse(c.efeito().getDadiva().getVantagemNivel(), 1))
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

    /** Uma consulta só; as partes do jogo só são lidas quando há o que conferir. */
    private List<Concessao> concessoes(Long fichaId, TipoItemEfeito tipo) {
        List<Object[]> linhas = entityManager.createQuery("""
                        select i, e from FichaItem i join i.itemConfig c join c.efeitos e
                        where i.ficha.id = :ficha and i.equipado = true and e.tipoEfeito = :tipo
                        order by i.id, e.id""", Object[].class)
                .setParameter("ficha", fichaId)
                .setParameter("tipo", tipo)
                .getResultList();
        if (linhas.isEmpty()) {
            return List.of();
        }
        PartesDoJogo partes = partesDoJogoService.doJogo(
                ((ItemEfeito) linhas.getFirst()[1]).getItemConfig().getJogo().getId());
        if (!ligado(partes, tipo)) {
            return List.of();
        }
        boolean itemQuebra = partes.ligada(ParteDoJogo.DURABILIDADE);
        List<Concessao> concessoes = new ArrayList<>(linhas.size());
        for (Object[] linha : linhas) {
            FichaItem item = (FichaItem) linha[0];
            if (itemQuebra && item.getDuracaoAtual() != null && item.getDuracaoAtual() == 0) {
                continue;
            }
            concessoes.add(new Concessao(item.getNome(), (ItemEfeito) linha[1]));
        }
        return concessoes;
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
