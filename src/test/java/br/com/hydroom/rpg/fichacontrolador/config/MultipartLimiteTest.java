package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.io.IOException;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Limite de upload")
class MultipartLimiteTest {

    @Test
    @DisplayName("Aceita imagem de até 10 MB, como anunciado")
    void limiteDeUpload_acompanhaOAnunciado() throws IOException {
        Properties props = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"));

        assertThat(props.getProperty("spring.servlet.multipart.max-file-size")).isEqualTo("10MB");
        assertThat(props.getProperty("spring.servlet.multipart.max-request-size")).isEqualTo("12MB"); // imagem mais a miniatura
    }
}
