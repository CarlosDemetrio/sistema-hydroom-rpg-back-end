package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.io.IOException;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Propriedades de produção")
class PropriedadesDeProducaoTest {

    private static Properties ler(String arquivo) throws IOException {
        return PropertiesLoaderUtils.loadProperties(new ClassPathResource(arquivo));
    }

    @Test
    @DisplayName("Sem endereço de exemplo: um site alheio não vira destino do login nem origem aceita")
    void semEnderecoDeExemplo() throws IOException {
        assertThat(ler("application-prod.properties").values().toString()).doesNotContain("seu-dominio");
    }

    @Test
    @DisplayName("Do actuator, só a saúde e as métricas (que só respondem na porta interna)")
    void soSaudeEMetricas() throws IOException {
        assertThat(ler("application-prod.properties").getProperty("management.endpoints.web.exposure.include"))
                .isEqualTo("health,prometheus");
    }

    @Test
    @DisplayName("Sem chave de JWT: nada a usa")
    void semJwt() throws IOException {
        assertThat(ler("application.properties").stringPropertyNames()).noneMatch(p -> p.startsWith("app.jwt"));
    }
}
