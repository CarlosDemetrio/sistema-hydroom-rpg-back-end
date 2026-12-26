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

    private final RateLimitConfig limites = new RateLimitConfig(new RateLimitProperties());
    private final RateLimitFilter filtro = new RateLimitFilter(limites);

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
    @DisplayName("Trocar X-Forwarded-For ou X-Real-IP a cada pedido não escapa do limite (sem repasse)")
    void cabecalhoInventadoNaoEscapa() throws Exception {
        for (String cabecalho : new String[]{"X-Forwarded-For", "X-Real-IP"}) {
            String ip = "X-Real-IP".equals(cabecalho) ? "192.0.2.2" : "192.0.2.1";
            int ultimo = 0;
            for (int i = 0; i <= 60; i++) {
                var pedido = new MockHttpServletRequest("GET", "/oauth2/authorization/google");
                pedido.setRemoteAddr(ip);
                pedido.addHeader(cabecalho, "198.51.100." + i);
                var resposta = new MockHttpServletResponse();
                filtro.doFilter(pedido, resposta, new MockFilterChain());
                ultimo = resposta.getStatus();
            }
            assertThat(ultimo).as(cabecalho).isEqualTo(429);
        }
    }

    private int passam(int pedidos, java.util.function.IntFunction<String> endereco) throws Exception {
        int passaram = 0;
        for (int i = 0; i < pedidos; i++) {
            if (pedir(endereco.apply(i), "/oauth2/authorization/google") == 200) passaram++;
        }
        return passaram;
    }

    @Test
    @DisplayName("IPv6: endereços da mesma faixa /64 dividem o limite")
    void mesmaFaixaDivide() throws Exception {
        assertThat(passam(125, i -> "2001:db8:1:2::" + Integer.toHexString(i + 1))).isBetween(60, 62);
    }

    @Test
    @DisplayName("IPv6: faixas /64 diferentes não dividem o limite")
    void faixasDiferentesNao() throws Exception {
        passam(70, i -> "2001:db8:1:2::1");
        assertThat(pedir("2001:db8:1:3::1", "/oauth2/authorization/google")).isEqualTo(200);
    }

    @Test
    @DisplayName("O mesmo endereço escrito de formas diferentes conta como um")
    void formasDiferentes() throws Exception {
        String[] ipv6 = {"2001:db8:a:b::1", "2001:0DB8:000A:000B:0000:0000:0000:0001", "[2001:db8:a:b::1]"};
        assertThat(passam(120, i -> ipv6[i % ipv6.length])).isBetween(60, 62);
        String[] ipv4 = {MESA, "::ffff:" + MESA};
        assertThat(passam(120, i -> ipv4[i % ipv4.length])).isBetween(60, 62);
    }

    @Test
    @DisplayName("Muitos endereços não fazem o mapa crescer sem fim, e quem está barrado continua barrado")
    void mapaLimitado() throws Exception {
        for (int i = 0; i < 61; i++) {
            pedir(MESA, "/oauth2/authorization/google");
        }
        for (int i = 0; i < 12_000; i++) {
            pedir("2001:db8:0:" + Integer.toHexString(i) + "::1", "/oauth2/authorization/google");
        }
        assertThat(limites.contadores()).isLessThanOrEqualTo(10_000);
        assertThat(pedir(MESA, "/oauth2/authorization/google")).isEqualTo(429);
    }

    @Test
    @DisplayName("Pedidos ao mesmo tempo: passam exatamente os do teto e o mapa respeita o tamanho")
    void aoMesmoTempo() {
        var daMesa = new java.util.concurrent.atomic.AtomicInteger();
        java.util.stream.IntStream.range(0, 40_000).parallel().forEach(i -> {
            if (i % 100 == 0 && limites.resolveAuthBucket(MESA).tryConsume(1)) {
                daMesa.incrementAndGet();
            }
            limites.resolveBucket("2001:db8::" + i).tryConsume(1);
        });
        // 400 pedidos da mesa: o teto de 60, mais o pouco que o balde repõe enquanto o teste roda
        assertThat(daMesa.get()).isBetween(60, 70);
        assertThat(limites.contadores()).isLessThanOrEqualTo(10_000);
    }

    @Test
    @DisplayName("Mapa cheio só de barrados: os novos dividem um contador e ninguém ganha contagem nova")
    void cheioDeBarrados() {
        var propriedades = new RateLimitProperties();
        propriedades.setAuth(new RateLimitProperties.EndpointConfig(1, java.time.Duration.ofHours(1)));
        var cheio = new RateLimitConfig(propriedades);
        for (int i = 0; i < 10_000; i++) {
            cheio.resolveAuthBucket("2001:db8::" + i).tryConsume(1);
        }
        assertThat(cheio.resolveAuthBucket("198.51.100.1").tryConsume(1)).isTrue();
        assertThat(cheio.resolveAuthBucket("198.51.100.2").tryConsume(1)).isFalse();
        assertThat(cheio.resolveAuthBucket("2001:db8::0").tryConsume(1)).isFalse();
        assertThat(cheio.contadores()).isEqualTo(10_000);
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
