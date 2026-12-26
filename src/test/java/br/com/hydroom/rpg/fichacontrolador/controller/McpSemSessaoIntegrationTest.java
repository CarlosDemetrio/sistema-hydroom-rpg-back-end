package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import br.com.hydroom.rpg.fichacontrolador.service.ia.PropostaTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** Porta de verdade: o cookie e o filtro de sessão só existem no servidor. */
// Num endereço só: em todos, a porta sorteada pode já ser de outro programa em 127.0.0.1, e ele é quem responde
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.address=127.0.0.1")
@DisplayName("O /mcp não cria sessão")
class McpSemSessaoIntegrationTest extends PropostaTestBase {

    @LocalServerPort private int porta;
    @Autowired private ConexaoIaService conexoes;

    private final HttpClient http = HttpClient.newHttpClient();

    @AfterEach
    void apagarConexoes() {
        jdbc.update("DELETE FROM conexoes_ia");
        jdbc.update("DELETE FROM configuracao_ia");
    }

    @Test
    @DisplayName("Pedido aceito ou recusado volta sem Set-Cookie e não grava linha na tabela de sessões")
    void semCookieESemLinha() throws Exception {
        conexoes.definirLigada(true);
        String chave = conexoes.criarChave(jogoId, "Claude", NivelConexaoIa.PROPOR, 30).chave();
        long antes = sessoes();

        HttpResponse<String> aceito = listarFerramentas(chave);
        HttpResponse<String> recusado = listarFerramentas("hyd_errada");

        assertThat(aceito.statusCode()).isEqualTo(200);
        assertThat(aceito.body()).contains("\"tools\"");
        assertThat(recusado.statusCode()).isEqualTo(401);
        assertThat(aceito.headers().allValues("Set-Cookie")).isEmpty();
        assertThat(recusado.headers().allValues("Set-Cookie")).isEmpty();
        assertThat(sessoes()).isEqualTo(antes);
    }

    private long sessoes() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM spring_session", Long.class);
    }

    private HttpResponse<String> listarFerramentas(String chave) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + "/mcp"))
                .header("Authorization", "Bearer " + chave)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}"))
                .build(), HttpResponse.BodyHandlers.ofString());
    }
}
