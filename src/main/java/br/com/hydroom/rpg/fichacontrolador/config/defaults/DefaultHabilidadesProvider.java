package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Stream;

/**
 * As habilidades prontas de cada classe, de {@code defaults/habilidades-padrao.json} e
 * {@code defaults/habilidades-raciais-padrao.json}, as comuns primeiro. Lidas na subida: arquivo ausente ou inválido derruba, para um jogo nunca nascer sem elas. A anterior de uma evolução
 * vem antes dela no arquivo.
 */
@Component
public class DefaultHabilidadesProvider {

    public record Arquivo(List<Habilidade> habilidades) {}

    public record Habilidade(String nome, List<String> classes, Integer nivelMinimo, String evoluiDe,
                             Integer custoEssencia, String danoEfeito, String descricao, List<String> tags) {}

    private final List<Habilidade> habilidades = Stream.concat(
            carregar("defaults/habilidades-padrao.json").stream(),
            carregar("defaults/habilidades-raciais-padrao.json").stream()).toList();

    public List<Habilidade> get() {
        return habilidades;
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
