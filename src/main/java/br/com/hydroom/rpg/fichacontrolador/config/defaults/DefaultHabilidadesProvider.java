package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * As habilidades prontas de cada classe, de {@code defaults/habilidades-prontas.json}. Lidas na subida:
 * arquivo ausente ou inválido derruba, para um jogo nunca nascer sem elas. A anterior de uma evolução
 * vem antes dela no arquivo.
 */
@Component
public class DefaultHabilidadesProvider {

    public record Arquivo(List<Habilidade> habilidades) {}

    public record Habilidade(String nome, List<String> classes, Integer nivelMinimo, String evoluiDe,
                             Integer custoEssencia, String danoEfeito, String descricao, List<String> tags,
                             List<String> badalares) {}

    private final List<Habilidade> habilidades = carregar("defaults/habilidades-prontas.json");

    private final List<Habilidade> anteriores = carregar("defaults/habilidades-padrao.json");

    public List<Habilidade> get() {
        return habilidades;
    }

    /** As da primeira versão: a referência de "como saiu de fábrica". */
    public List<Habilidade> anteriores() {
        return anteriores;
    }

    private static List<Habilidade> carregar(String caminho) {
        try (InputStream entrada = new ClassPathResource(caminho).getInputStream()) {
            Arquivo arquivo = JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .build()
                    .readValue(entrada, Arquivo.class);
            if (arquivo.habilidades() == null || arquivo.habilidades().isEmpty()) {
                throw new IllegalStateException(caminho + " sem habilidades");
            }
            return List.copyOf(arquivo.habilidades());
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler " + caminho, e);
        }
    }
}
