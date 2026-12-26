package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-94: etapa, prospecção e sessão por HTTP")
class RenascimentoHttpIntegrationTest extends ContratoMvcTestBase {

    @Test
    @DisplayName("Do renascimento ao fim da sessão, com os papéis e os corpos inválidos")
    void caminhoInteiro() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Kael\",\"jogadorId\":" + jogador.getId() + ",\"isNpc\":false}",
                jogo.getId());
        entityManager.createQuery("update Ficha f set f.status = 'ATIVA' where f.id = :id")
                .setParameter("id", ficha).executeUpdate();

        como(jogador, put("/api/v1/fichas/{f}/renascimentos", ficha)
                .content("{\"renascimentos\":1,\"ascensoes\":0}"))
                .andExpect(status().isForbidden());
        como(mestre, put("/api/v1/fichas/{f}/renascimentos", ficha).content("{\"ascensoes\":0}"))
                .andExpect(status().isBadRequest());
        como(mestre, put("/api/v1/fichas/{f}/renascimentos", ficha)
                .content("{\"renascimentos\":1,\"ascensoes\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.renascimento.renascimentos").value(1))
                .andExpect(jsonPath("$.gloria.maximo").value(10));

        como(jogador, post("/api/v1/fichas/{f}/prospeccao/vinte", ficha).content("{\"chave\":\" \"}"))
                .andExpect(status().isBadRequest());
        var ganho = como(jogador, post("/api/v1/fichas/{f}/prospeccao/vinte", ficha).content("{\"chave\":\"http-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.daSessao == 1)].maximoNaSessao").value(4));
        Integer dado = ler(ganho, "$[?(@.daSessao == 1)].dadoProspeccaoConfigId").toString()
                .replaceAll("\\D", "").transform(Integer::valueOf);
        var lista = como(jogador, get("/api/v1/fichas/{f}/prospeccao/ganhos", ficha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].desfeito").value(false));
        Integer ganhoId = ler(lista, "$[0].id");
        como(jogador, delete("/api/v1/fichas/{f}/prospeccao/ganhos/{g}", ficha, ganhoId))
                .andExpect(status().isOk());
        como(jogador, post("/api/v1/fichas/{f}/prospeccao/vinte", ficha).content("{\"chave\":\"http-2\"}"))
                .andExpect(status().isOk());

        String quantidade = "{\"dadoProspeccaoConfigId\":" + dado + ",\"quantidade\":3}";
        como(jogador, put("/api/v1/fichas/{f}/prospeccao", ficha).content(quantidade))
                .andExpect(status().isForbidden());
        como(jogador, get("/api/v1/jogos/{j}/sessao", jogo.getId())).andExpect(status().isForbidden());
        como(jogador, post("/api/v1/jogos/{j}/sessao/encerrar", jogo.getId()).content("{\"atual\":0}"))
                .andExpect(status().isForbidden());
        como(mestre, post("/api/v1/jogos/{j}/sessao/encerrar", jogo.getId()).content("{}"))
                .andExpect(status().isBadRequest());
        como(mestre, get("/api/v1/jogos/{j}/sessao", jogo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atual").value(0))
                .andExpect(jsonPath("$.temRenascido").value(true))
                .andExpect(jsonPath("$.sobras[0].quantidade").value(1));
        como(mestre, put("/api/v1/fichas/{f}/prospeccao", ficha)
                .content("{\"dadoProspeccaoConfigId\":" + dado + ",\"quantidade\":0}"))
                .andExpect(status().isOk());
        var encerrada = como(mestre, post("/api/v1/jogos/{j}/sessao/encerrar", jogo.getId()).content("{\"atual\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sobras").isEmpty());
        Integer sessao = ler(encerrada, "$.ultima.id");
        como(jogador, post("/api/v1/fichas/{f}/prospeccao/usar", ficha)
                .content("{\"dadoProspeccaoConfigId\":" + dado + "}"))
                .andExpect(status().is4xxClientError());
        como(mestre, delete("/api/v1/jogos/{j}/sessao/{s}", jogo.getId(), sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sobras[0].quantidade").value(1));
        como(jogador, post("/api/v1/fichas/{f}/prospeccao/usar", ficha)
                .content("{\"dadoProspeccaoConfigId\":" + dado + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.anulaErro").value(false))
                .andExpect(jsonPath("$.devolve").value(true));
    }
}
