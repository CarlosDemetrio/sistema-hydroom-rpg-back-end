package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Sem a propriedade, nenhuma porta nova")
class MetricasDesligadasIntegrationTest {

    @Autowired private WebServerApplicationContext contexto;
    @Autowired private PortaDeMetricas portaDeMetricas;

    @Test
    @DisplayName("Um conector só, e as métricas não respondem")
    void desligado() throws Exception {
        TomcatWebServer servidor = (TomcatWebServer) contexto.getWebServer();
        assertThat(servidor.getTomcat().getService().findConnectors()).hasSize(1);
        assertThat(portaDeMetricas.porta()).isEqualTo(-1);

        HttpResponse<String> resposta = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + servidor.getPort() + "/actuator/prometheus")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(resposta.statusCode()).isEqualTo(404);
    }
}
