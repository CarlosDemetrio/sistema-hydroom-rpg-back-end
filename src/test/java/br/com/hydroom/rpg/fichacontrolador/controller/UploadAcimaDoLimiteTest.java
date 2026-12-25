package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * O limite de multipart só é aplicado pelo servidor real (MockMvc ignora),
 * por isso o teste sobe o Tomcat com um limite próprio de 1 KB.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.servlet.multipart.max-file-size=1KB",
                "spring.servlet.multipart.max-request-size=10KB"
        })
@ActiveProfiles("test")
@Import(UploadAcimaDoLimiteTest.SemLogin.class)
@DisplayName("Upload de imagem acima do limite")
class UploadAcimaDoLimiteTest {

    /** Libera só a rota de upload: a recusa por tamanho acontece antes do controller. */
    @TestConfiguration
    static class SemLogin {
        @Bean
        @Order(Ordered.HIGHEST_PRECEDENCE)
        SecurityFilterChain uploadSemLogin(HttpSecurity http) throws Exception {
            return http.securityMatcher("/api/v1/fichas/*/imagens")
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .build();
        }
    }

    @Value("${local.server.port}")
    private int porta;

    @Test
    @DisplayName("arquivo cortado no meio continua 400")
    void cortadoNoMeio() throws Exception {
        HttpResponse<String> response = enviar("--limite\r\n"
                + "Content-Disposition: form-data; name=\"arquivo\"; filename=\"foto.png\"\r\n\r\nxx");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).doesNotContain("código");
    }

    private HttpResponse<String> enviar(String corpo) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + porta + "/api/v1/fichas/1/imagens"))
                .header("Content-Type", "multipart/form-data; boundary=limite")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    @DisplayName("responde 413 com mensagem clara")
    void responde413() throws Exception {
        String corpo = "--limite\r\n"
                + "Content-Disposition: form-data; name=\"arquivo\"; filename=\"foto.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n"
                + "x".repeat(8 * 1024 * 1024)
                + "\r\n--limite--\r\n";
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + porta + "/api/v1/fichas/1/imagens"))
                .header("Content-Type", "multipart/form-data; boundary=limite")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();

        HttpResponse<String> response;
        try (HttpClient client = HttpClient.newHttpClient()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        }

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(response.body()).contains("A imagem é grande demais. O limite é 10 MB.");
    }
}
