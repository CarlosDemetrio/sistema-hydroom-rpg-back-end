package br.com.hydroom.rpg.fichacontrolador.config.defaults;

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

    private static final String CAMINHO = "defaults/itens-padrao.json";

    private CatalogoPadraoDeItens() {}

    static Arquivo ler() {
        return Lido.ARQUIVO;
    }

    private static final class Lido {
        static final Arquivo ARQUIVO = carregar();
    }

    private static Arquivo carregar() {
        try (InputStream entrada = new ClassPathResource(CAMINHO).getInputStream()) {
            Arquivo arquivo = JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .build()
                    .readValue(entrada, Arquivo.class);
            if (arquivo.itens() == null || arquivo.itens().isEmpty()
                    || arquivo.kitsDeClasse() == null || arquivo.kitsDeClasse().isEmpty()) {
                throw new IllegalStateException(CAMINHO + " sem itens ou sem kits");
            }
            return arquivo;
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler " + CAMINHO, e);
        }
    }
}
