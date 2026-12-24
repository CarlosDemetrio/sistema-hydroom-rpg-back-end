package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("POST /fichas/{id}/sessao/acoes — contrato HTTP")
class FichaAcoesSessaoControllerTest extends ContratoMvcTestBase {

    private static final String URL = "/api/v1/fichas/{id}/sessao/acoes";

    @Autowired private JdbcTemplate jdbc;

    private Long fichaId;

    @BeforeEach
    void criarFicha() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        fichaId = criarEObterId("/api/v1/jogos/{jogoId}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId()), jogo.getId());
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 18, vida_total = 18 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE fichas SET jogador_id = ? WHERE id = ?", jogador.getId(), fichaId);
    }

    @Test
    @DisplayName("200 com o estado atual e um resultado por ação, na ordem")
    void sucesso() throws Exception {
        como(jogador, post(URL, fichaId).content("""
                {"acoes":[{"id":"my1rbln8-1d74tk","tipo":"VIDA","valor":-5},
                          {"id":"my1rblnb-0q9d3m","tipo":"DESFAZER","alvo":"nao-existe-1"}]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado.vidaAtual").value(13))
                .andExpect(jsonPath("$.estado.vidaTotal").value(18))
                .andExpect(jsonPath("$.estado.essenciaAtual").isNumber())
                .andExpect(jsonPath("$.estado.essenciaTotal").isNumber())
                .andExpect(jsonPath("$.estado.podeEditar").value(true))
                .andExpect(jsonPath("$.estado.membros").isArray())
                .andExpect(jsonPath("$.resultados", hasSize(2)))
                .andExpect(jsonPath("$.resultados[0].id").value("my1rbln8-1d74tk"))
                .andExpect(jsonPath("$.resultados[0].vida").value(-5))
                .andExpect(jsonPath("$.resultados[0].essencia").value(0))
                .andExpect(jsonPath("$.resultados[0].membroId").value(nullValue()))
                .andExpect(jsonPath("$.resultados[0].membro").value(0))
                .andExpect(jsonPath("$.resultados[0].motivo").value(nullValue()))
                .andExpect(jsonPath("$.resultados[1].motivo").value("Não dá mais para desfazer essa mudança."));

        como(jogador, get("/api/v1/fichas/{id}/estado-combate", fichaId))
                .andExpect(jsonPath("$.podeEditar").value(true));
    }

    @Test
    @DisplayName("400 para lote ou ação malformados")
    void requisicaoInvalida() throws Exception {
        String acao = "{\"id\":\"abcdefgh-%d\",\"tipo\":\"VIDA\",\"valor\":-1}";
        String demais = java.util.stream.IntStream.range(0, 51).mapToObj(acao::formatted)
                .collect(java.util.stream.Collectors.joining(","));
        for (String corpo : new String[]{
                "{}",
                "{\"acoes\":[]}",
                "{\"acoes\":[" + demais + "]}",
                "{\"acoes\":[null]}",
                "{\"acoes\":[{\"id\":\"curto\",\"tipo\":\"VIDA\",\"valor\":-1}]}",
                "{\"acoes\":[{\"id\":\"com_sublinhado\",\"tipo\":\"VIDA\",\"valor\":-1}]}",
                "{\"acoes\":[{\"id\":\"abcdefgh-1\",\"valor\":-1}]}",
                "{\"acoes\":[{\"id\":\"abcdefgh-1\",\"tipo\":\"OUTRO\",\"valor\":-1}]}"}) {
            como(jogador, post(URL, fichaId).content(corpo)).andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("403 sem permissão de escrita e no RESTAURAR do jogador")
    void proibido() throws Exception {
        var intruso = criarUsuario("Intruso", "JOGADOR");
        participar(jogo, intruso, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        como(intruso, post(URL, fichaId)
                .content("{\"acoes\":[{\"id\":\"abcdefgh-1\",\"tipo\":\"VIDA\",\"valor\":-1}]}"))
                .andExpect(status().isForbidden());
        como(jogador, post(URL, fichaId)
                .content("{\"acoes\":[{\"id\":\"abcdefgh-2\",\"tipo\":\"RESTAURAR\"}]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("404 para ficha que não existe")
    void fichaInexistente() throws Exception {
        como(mestre, post(URL, 999_999L)
                .content("{\"acoes\":[{\"id\":\"abcdefgh-1\",\"tipo\":\"VIDA\",\"valor\":-1}]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("422 para valor, membro ou alvo inválidos")
    void regraViolada() throws Exception {
        for (String acao : new String[]{
                "\"tipo\":\"VIDA\"",
                "\"tipo\":\"VIDA\",\"valor\":0",
                "\"tipo\":\"ESSENCIA\",\"valor\":100001",
                "\"tipo\":\"MEMBRO\",\"valor\":-1",
                "\"tipo\":\"DESFAZER\""}) {
            como(jogador, post(URL, fichaId).content("{\"acoes\":[{\"id\":\"abcdefgh-1\"," + acao + "}]}"))
                    .andExpect(status().isUnprocessableEntity());
        }
    }
}
