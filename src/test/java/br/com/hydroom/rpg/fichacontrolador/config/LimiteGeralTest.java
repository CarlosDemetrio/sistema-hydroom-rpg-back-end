package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Limite geral de requisições")
class LimiteGeralTest {

    @Test
    @DisplayName("600 por minuto: a mesa divide o Wi-Fi e cada evento gera uma busca. O de login não muda")
    void limites() throws IOException {
        // Lê o arquivo que vai para o ar: os testes usam limites próprios.
        Properties producao = PropertiesLoaderUtils.loadProperties(new org.springframework.core.io.FileSystemResource(
                Path.of("src/main/resources/application.properties")));

        assertThat(producao.getProperty("app.rate-limit.general.capacity")).isEqualTo("600");
        assertThat(producao.getProperty("app.rate-limit.auth.capacity")).isEqualTo("10");
    }
}
