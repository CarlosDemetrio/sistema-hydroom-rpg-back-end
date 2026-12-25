package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Contrato HTTP das condições")
class CondicaoContratoIntegrationTest extends ContratoMvcTestBase {

    @Autowired private JdbcTemplate jdbc;

    private Long ficha;
    private Long npc;
    private Long condicao;

    @BeforeEach
    void cenario() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        ficha = criarEObterId("/api/v1/jogos/{j}/fichas", "{\"jogoId\":%d,\"nome\":\"Herói\",\"jogadorId\":%d}"
                .formatted(jogo.getId(), jogador.getId()), jogo.getId());
        npc = criarEObterId("/api/v1/jogos/{j}/npcs", "{\"jogoId\":%d,\"nome\":\"Vilão Secreto\"}"
                .formatted(jogo.getId()), jogo.getId());
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id in (?, ?)", ficha, npc);
        // Caído é uma das que o jogador pode aplicar
        condicao = jdbc.queryForObject("select id from condicoes_config where jogo_id = ? and nome = 'Caído'",
                Long.class, jogo.getId());
    }

    @Test
    @DisplayName("Estado de combate no formato que a tela lê")
    void estado() throws Exception {
        como(mestre, post("/api/v1/fichas/{f}/condicoes", ficha).content("{\"condicaoId\":" + condicao + "}"))
                .andExpect(status().isOk());

        String corpo = como(jogador, get("/api/v1/fichas/{f}/estado-combate", ficha)).andExpect(status().isOk())
                .andExpect(jsonPath("$.condicoes[0].id").isNumber())
                .andExpect(jsonPath("$.condicoes[0].condicaoId").value(condicao.intValue()))
                .andExpect(jsonPath("$.condicoes[0].nome").value("Caído"))
                .andExpect(jsonPath("$.condicoes[0].cor").value("#8D6E63"))
                .andExpect(jsonPath("$.condicoes[0].duracaoTipo").value("ATE_RETIRAR"))
                .andExpect(jsonPath("$.condicoes[0].acumulos").value(1))
                .andExpect(jsonPath("$.condicoes[0].efeitos[0].alvoNome").value("Esquiva"))
                .andExpect(jsonPath("$.condicoes[0].efeitos[0].valor").value(-2))
                .andExpect(jsonPath("$.condicoes[0].podeRemover").value(true))
                .andExpect(jsonPath("$.aplicaveis[*].nome").value(org.hamcrest.Matchers.contains(
                        "Caído", "Sangrando")))
                .andReturn().getResponse().getContentAsString();
        System.out.println("ESTADO-COMBATE " + corpo);
    }

    @Test
    @DisplayName("NPC escondido: toda rota de ficha responde 404 ao jogador, e as do jogo, 403")
    void npcEscondido() throws Exception {
        como(mestre, post("/api/v1/fichas/{f}/condicoes", npc).content("{\"condicaoId\":" + condicao + "}"))
                .andExpect(status().isOk());

        for (MockHttpServletRequestBuilder pedido : List.of(
                get("/api/v1/fichas/{f}/condicoes", npc),
                post("/api/v1/fichas/{f}/condicoes", npc).content("{\"condicaoId\":" + condicao + "}"),
                delete("/api/v1/fichas/{f}/condicoes/{c}", npc, 1),
                get("/api/v1/fichas/{f}/estado-combate", npc))) {
            String corpo = como(jogador, pedido).andExpect(status().isNotFound())
                    .andReturn().getResponse().getContentAsString();
            assertThat(corpo).doesNotContain("Vilão", "Caído");
        }
        doJogo(jogador, 403);
    }

    @Test
    @DisplayName("Pedido fora do formato é 400; regra é 422; Mestre passa pelas rotas do jogo")
    void validacoes() throws Exception {
        String base = "/api/v1/jogos/" + jogo.getId() + "/condicoes/";
        for (String avanco : List.of("{\"acaoId\":\"curto\",\"fichaIds\":[1]}",
                "{\"acaoId\":\"acao-valida-1\",\"fichaIds\":[]}",
                "{\"acaoId\":\"acao_invalida\",\"fichaIds\":[1]}")) {
            como(mestre, post(base + "avancar-rodada").content(avanco)).andExpect(status().isBadRequest());
        }
        como(mestre, post("/api/v1/fichas/{f}/condicoes", ficha)
                .content("{\"condicaoId\":%d,\"duracaoTipo\":\"RODADAS\",\"rodadas\":100}".formatted(condicao)))
                .andExpect(status().isBadRequest());
        como(mestre, post("/api/v1/fichas/{f}/condicoes", ficha)
                .content("{\"condicaoId\":%d,\"duracaoTipo\":\"RODADAS\"}".formatted(condicao)))
                .andExpect(status().isUnprocessableEntity());
        como(mestre, post("/api/v1/fichas/{f}/condicoes", ficha).content("{\"condicaoId\":999999}"))
                .andExpect(status().isNotFound());
        como(mestre, post("/api/v1/configuracoes/condicoes").content(
                ("{\"jogoId\":%d,\"nome\":\"X\",\"cor\":\"vermelho\",\"duracaoTipo\":\"ATE_RETIRAR\"}")
                        .formatted(jogo.getId()))).andExpect(status().isBadRequest());
        como(mestre, post("/api/v1/configuracoes/condicoes").content(
                ("{\"jogoId\":%d,\"nome\":\"X\",\"cor\":\"#000000\",\"duracaoTipo\":\"ATE_RETIRAR\"}")
                        .formatted(jogo.getId()))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.efeitos").isEmpty());
        doJogo(mestre, 200);
    }

    private void doJogo(br.com.hydroom.rpg.fichacontrolador.model.Usuario quem, int esperado) throws Exception {
        String base = "/api/v1/jogos/" + jogo.getId();
        for (MockHttpServletRequestBuilder pedido : List.of(
                get(base + "/condicoes/ativas"),
                post(base + "/condicoes/aplicar").content(
                        "{\"fichaIds\":[%d],\"condicaoId\":%d}".formatted(npc, condicao)),
                post(base + "/condicoes/avancar-rodada").content(
                        "{\"acaoId\":\"acao-0001\",\"fichaIds\":[%d]}".formatted(npc)),
                post(base + "/configuracoes/condicoes/padrao"))) {
            como(quem, pedido).andExpect(status().is(esperado));
        }
    }
}
