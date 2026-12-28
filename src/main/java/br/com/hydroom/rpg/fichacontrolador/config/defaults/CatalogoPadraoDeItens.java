package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemEfeitoDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemRequisitoDefault;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

/**
 * Os itens e o equipamento das classes de um jogo novo, lidos uma vez de {@code defaults/itens-padrao.json}.
 * Arquivo ausente ou inválido derruba a subida: um jogo nunca nasce com o catálogo vazio.
 */
public final class CatalogoPadraoDeItens {

    public record Arquivo(List<Item> itens, List<Kit> kitsDeClasse) {}

    public record Item(String nome, String raridade, String tipo, BigDecimal peso, Integer valorEmPrata,
                       Integer duracaoPadrao, int nivelMinimo, String propriedades, String descricao, String icone,
                       int ordemExibicao, List<Efeito> efeitos, List<ItemRequisitoDefault> requisitos) {}

    public record Efeito(TipoItemEfeito tipoEfeito, String bonusNome, String atributoSigla, String aptidaoNome,
                         Integer valorFixo, String dadoNome, Integer dadoFaces, Integer dadoQuantidade) {

        ItemEfeitoDefault paraDefault() {
            return new ItemEfeitoDefault(tipoEfeito, bonusNome, atributoSigla, valorFixo, null, dadoNome,
                    dadoFaces, dadoQuantidade, aptidaoNome);
        }
    }

    public record Kit(String classe, List<Linha> fixos, List<List<Linha>> grupos) {}

    public record Linha(String item, int quantidade) {}

    public record KitDeAventureiro(String nome, String descricao, String icone, int ordemExibicao,
                                   List<Linha> pecas) {}

    /** Como o item pronto saiu quando ainda pedia nível: é com isso que se sabe se o Mestre mexeu nele. */
    public record ItemPorNivel(String nome, int nivelMinimo, List<ItemRequisitoDefault> requisitos) {}

    private static final String CAMINHO = "defaults/itens-padrao.json";
    private static final String CAMINHO_POR_NIVEL = "defaults/itens-por-nivel.json";
    private static final String CAMINHO_ANTERIOR = "defaults/itens-padrao-anterior.json";
    private static final String CAMINHO_DOS_KITS = "defaults/kits-padrao.json";

    private CatalogoPadraoDeItens() {}

    static Arquivo ler() {
        return Lido.ARQUIVO;
    }

    /** O catálogo da versão anterior: é com ele que se sabe se o Mestre mexeu num item pronto. */
    public static List<ItemConfigDefault> itensAnteriores() {
        return AnterioresLidos.ITENS;
    }

    static ItemConfigDefault paraDefault(Item i) {
        return new ItemConfigDefault(i.nome(), i.raridade(), i.tipo(), i.peso(), i.valorEmPrata(),
                i.duracaoPadrao(), i.nivelMinimo(), i.propriedades(), i.ordemExibicao(),
                i.efeitos().stream().map(Efeito::paraDefault).toList(),
                i.descricao(), i.icone(), i.requisitos());
    }

    /** Os kits de aventureiro de um jogo novo, de {@code defaults/kits-padrao.json}. */
    public static List<KitDeAventureiro> kitsDeAventureiro() {
        return KitsLidos.KITS;
    }

    public static List<ItemPorNivel> itensPorNivel() {
        return PorNivelLidos.ITENS;
    }

    private static final class Lido {
        static final Arquivo ARQUIVO = carregar();
    }

    private static final class AnterioresLidos {
        static final List<ItemConfigDefault> ITENS = ler(CAMINHO_ANTERIOR, Arquivo.class).itens().stream()
                .map(CatalogoPadraoDeItens::paraDefault).toList();
    }

    /** Item da primeira versão do catálogo, que só pedia nível. {@code alvo} nulo: passa a não pedir nada. */
    public record ItemDaPrimeiraVersao(String nome, int nivelMinimo, String alvo) {}

    public static List<ItemDaPrimeiraVersao> itensDaPrimeiraVersao() {
        return PorNivelLidos.PRIMEIRA;
    }

    private static final class PorNivelLidos {
        static final List<ItemPorNivel> ITENS = List.of(ler(CAMINHO_POR_NIVEL, ItemPorNivel[].class));
        static final List<ItemDaPrimeiraVersao> PRIMEIRA = List.of(
                ler("defaults/itens-da-primeira-versao-por-nivel.json", ItemDaPrimeiraVersao[].class));
    }

    private static final class KitsLidos {
        static final List<KitDeAventureiro> KITS = List.of(ler(CAMINHO_DOS_KITS, KitDeAventureiro[].class));
    }

    private static Arquivo carregar() {
        Arquivo arquivo = ler(CAMINHO, Arquivo.class);
        if (arquivo.itens() == null || arquivo.itens().isEmpty()
                || arquivo.kitsDeClasse() == null || arquivo.kitsDeClasse().isEmpty()) {
            throw new IllegalStateException(CAMINHO + " sem itens ou sem kits");
        }
        return arquivo;
    }

    private static <T> T ler(String caminho, Class<T> tipo) {
        try (InputStream entrada = new ClassPathResource(caminho).getInputStream()) {
            return JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .build()
                    .readValue(entrada, tipo);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler " + caminho, e);
        }
    }
}
