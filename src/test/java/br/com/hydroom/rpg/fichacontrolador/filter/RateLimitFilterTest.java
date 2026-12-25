package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.config.RateLimitProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Limite por IP: uma mesa inteira no mesmo Wi-Fi")
class RateLimitFilterTest {

    private static final String MESA = "203.0.113.10";

    private final RateLimitFilter filtro = new RateLimitFilter(new RateLimitConfig(new RateLimitProperties()));

    private int pedir(String ip, String caminho) throws Exception {
        var pedido = new MockHttpServletRequest("GET", caminho);
        pedido.setRemoteAddr(ip);
        var resposta = new MockHttpServletResponse();
        filtro.doFilter(pedido, resposta, new MockFilterChain());
        return resposta.getStatus();
    }

    @Test
    @DisplayName("10 aparelhos entrando juntos, com até 3 tentativas cada, não são barrados")
    void mesaEntraJunta() throws Exception {
        for (int tentativa = 0; tentativa < 30; tentativa++) {
            assertThat(pedir(MESA, "/oauth2/authorization/google")).isEqualTo(200);
            assertThat(pedir(MESA, "/login/oauth2/code/google")).isEqualTo(200);
        }
    }

    @Test
    @DisplayName("Entrada repetida além disso continua barrada")
    void abusoNaEntrada() throws Exception {
        for (int i = 0; i < 60; i++) {
            pedir(MESA, "/oauth2/authorization/google");
        }
        assertThat(pedir(MESA, "/oauth2/authorization/google")).isEqualTo(429);
    }

    @Test
    @DisplayName("10 jogadores a 120 pedidos e o Mestre no mesmo minuto não são barrados")
    void mesaJoga() throws Exception {
        for (int i = 0; i < 10 * 120 + 200; i++) {
            assertThat(pedir(MESA, "/api/v1/fichas/1")).isEqualTo(200);
        }
    }

    @Test
    @DisplayName("Rajada acima do limite é barrada, e outro IP segue livre")
    void abusoGeral() throws Exception {
        long barrados = 0;
        for (int i = 0; i < 3000; i++) {
            if (pedir(MESA, "/api/v1/fichas/1") == 429) barrados++;
        }
        assertThat(barrados).isGreaterThan(1000);
        assertThat(pedir("198.51.100.7", "/api/v1/fichas/1")).isEqualTo(200);
    }

    @Test
    @DisplayName("application.properties traz os mesmos números do padrão")
    void propriedadesBatemComOPadrao() throws IOException {
        var arquivo = new Properties();
        try (InputStream in = Files.newInputStream(Path.of("src/main/resources/application.properties"))) {
            arquivo.load(in);
        }
        var padrao = new RateLimitProperties();
        assertThat(arquivo.getProperty("app.rate-limit.general.capacity"))
                .isEqualTo(String.valueOf(padrao.getGeneral().getCapacity()));
        assertThat(arquivo.getProperty("app.rate-limit.auth.capacity"))
                .isEqualTo(String.valueOf(padrao.getAuth().getCapacity()));
        assertThat(arquivo.getProperty("app.rate-limit.mcp.capacity"))
                .isEqualTo(String.valueOf(padrao.getMcp().getCapacity()));
        assertThat(arquivo.getProperty("app.rate-limit.mcp-propostas.capacity"))
                .isEqualTo(String.valueOf(padrao.getMcpPropostas().getCapacity()));
    }
}
