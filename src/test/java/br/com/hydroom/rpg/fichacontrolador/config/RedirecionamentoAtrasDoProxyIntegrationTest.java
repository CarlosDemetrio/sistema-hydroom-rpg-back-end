package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** Em produção há um proxy na frente, e é a estratégia "framework" que lê os cabeçalhos dele. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.forward-headers-strategy=framework")
@ActiveProfiles("test")
@DisplayName("Redirecionamento atrás do proxy")
class RedirecionamentoAtrasDoProxyIntegrationTest {

    @LocalServerPort private int porta;

    @Test
    @DisplayName("O início do login responde 302, com o endereço de volta que o proxy informou")
    void inicioDoLoginResponde302() throws Exception {
        HttpResponse<String> inicio = HttpClient.newHttpClient().send(HttpRequest
                .newBuilder(URI.create("http://localhost:" + porta + "/oauth2/authorization/google"))
                .header("X-Forwarded-Proto", "https")
                .header("X-Forwarded-Host", "ficha.example")
                .build(), HttpResponse.BodyHandlers.ofString());

        assertThat(inicio.statusCode()).isEqualTo(302);
        assertThat(inicio.headers().firstValue("Location").orElseThrow())
                .contains("redirect_uri=https://ficha.example/login/oauth2/code/google");
    }
}
