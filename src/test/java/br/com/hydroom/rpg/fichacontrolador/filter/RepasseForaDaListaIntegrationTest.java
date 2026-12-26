package br.com.hydroom.rpg.fichacontrolador.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** A lista tem um endereço que não é o da conexão e um nome que não resolve: sobe assim mesmo. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.forward-headers-strategy=framework",
                "app.proxy.confiaveis=192.0.2.10, repassador.invalid",
                "app.rate-limit.auth.capacity=3", "app.rate-limit.auth.refill-duration=PT1H"})
@ActiveProfiles("test")
@DisplayName("Repasse: fora da lista, o que vale é a conexão")
class RepasseForaDaListaIntegrationTest extends RepasseDaListaTestBase {

    @Test
    @DisplayName("Endereço, https e nome informados são ignorados")
    void foraDaListaEIgnorado() throws Exception {
        umFiltroSo();
        assertThat(destino("X-Forwarded-For", "203.0.113.1", "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "outro.example")).contains("redirect_uri=http://localhost:" + porta + "/");
        assertThat(destino("Forwarded", "for=203.0.113.2;proto=https;host=outro.example"))
                .contains("redirect_uri=http://localhost:" + porta + "/");
        destino("X-Forwarded-For", "203.0.113.3");

        assertThat(barrado(destino("X-Forwarded-For", "203.0.113.4"))).isTrue();
    }
}
