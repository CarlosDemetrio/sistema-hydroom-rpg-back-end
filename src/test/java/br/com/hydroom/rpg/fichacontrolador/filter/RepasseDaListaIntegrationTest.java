package br.com.hydroom.rpg.fichacontrolador.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** Porta de verdade: a conexão vem de localhost, que está ou não na lista. */
abstract class RepasseDaListaTestBase {

    static final String INICIO = "/oauth2/authorization/google";

    @LocalServerPort int porta;
    @Autowired ApplicationContext contexto;

    private final HttpClient http = HttpClient.newHttpClient();

    String destino(String... cabecalhos) throws IOException, InterruptedException {
        var pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + INICIO));
        if (cabecalhos.length > 0) {
            pedido.headers(cabecalhos);
        }
        return URLDecoder.decode(http.send(pedido.build(), HttpResponse.BodyHandlers.ofString())
                .headers().firstValue("Location").orElseThrow(), StandardCharsets.UTF_8);
    }

    boolean barrado(String destino) {
        return destino.contains("muitas_tentativas");
    }

    void umFiltroSo() {
        long filtros = contexto.getBeansOfType(FilterRegistrationBean.class).values().stream()
                .filter(r -> r.getFilter() instanceof ForwardedHeaderFilter).count();
        assertThat(filtros).isEqualTo(1);
    }
}

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.forward-headers-strategy=framework", "app.proxy.confiaveis=localhost",
                "app.rate-limit.auth.capacity=3", "app.rate-limit.auth.refill-duration=PT1H"})
@ActiveProfiles("test")
@DisplayName("Repasse: quem está na lista informa endereço e https")
class RepasseDaListaIntegrationTest extends RepasseDaListaTestBase {

    @Test
    @DisplayName("https e nome valem, e o limite é por endereço informado")
    void confiavelRepassa() throws Exception {
        umFiltroSo();
        assertThat(destino("X-Forwarded-For", "203.0.113.1", "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "ficha.example")).contains("redirect_uri=https://ficha.example/");
        destino("X-Forwarded-For", "203.0.113.1");
        destino("X-Forwarded-For", "203.0.113.1");

        assertThat(barrado(destino("X-Forwarded-For", "203.0.113.1"))).isTrue();
        assertThat(barrado(destino("X-Forwarded-For", "203.0.113.2"))).isFalse();
    }
}
