package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.config.RateLimitProperties;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutorizacoesIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Chave errada no /mcp conta por endereço, com a mesma regra do login")
class ChaveMcpFilterTest {

    private final ConexaoIaService conexoes = mock(ConexaoIaService.class);
    private final ChaveMcpFilter filtro = new ChaveMcpFilter(
            conexoes, mock(AutorizacoesIa.class), new RateLimitConfig(new RateLimitProperties()), "https://site.example");

    @BeforeEach
    void ligar() {
        when(conexoes.ligada()).thenReturn(true);
        when(conexoes.autenticar(any())).thenReturn(java.util.Optional.empty());
    }

    @Test
    @DisplayName("IPv6: trocar de endereço dentro da faixa /64 não escapa; outra faixa segue livre")
    void faixaIpv6() throws Exception {
        // 60 por minuto, e reabastece um por segundo enquanto o teste anda
        assertThat(recusasSemBarrar(125, i -> "2001:db8:1:2::" + Integer.toHexString(i + 1))).isBetween(60, 62);
        assertThat(pedir("2001:db8:1:3::1")).isEqualTo(401);
    }

    @Test
    @DisplayName("IPv4 conta por endereço, e escrito como IPv6 é o mesmo")
    void ipv4() throws Exception {
        String[] formas = {"203.0.113.10", "::ffff:203.0.113.10"};
        assertThat(recusasSemBarrar(125, i -> formas[i % 2])).isBetween(60, 62);
        assertThat(pedir("203.0.113.11")).isEqualTo(401);
    }

    private int recusasSemBarrar(int pedidos, IntFunction<String> endereco) throws Exception {
        int recusas = 0;
        for (int i = 0; i < pedidos; i++) {
            recusas += pedir(endereco.apply(i)) == 401 ? 1 : 0;
        }
        return recusas;
    }

    private int pedir(String endereco) throws Exception {
        var pedido = new MockHttpServletRequest("POST", "/mcp");
        pedido.setRemoteAddr(endereco);
        pedido.addHeader("Authorization", "Bearer hyd_errada");
        var resposta = new MockHttpServletResponse();
        filtro.doFilter(pedido, resposta, new MockFilterChain());
        return resposta.getStatus();
    }
}
