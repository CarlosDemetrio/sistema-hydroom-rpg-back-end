package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederProspeccaoRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("CT-17 e J45 - descrição e prospecção da ficha")
class FichaContratoIntegrationTest extends ContratoMvcTestBase {

    private Long criarFicha() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    @Test
    void putSalvaDescricaoENullMantem() throws Exception {
        Long id = criarFicha();
        como(jogador, put("/api/v1/fichas/{id}", id).content("{\"descricao\":\"Alto e calado\"}"))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{id}", id).content("{\"nome\":\"Outro\"}")).andExpect(status().isOk());
        sincronizar();
        assertThat(entityManager.find(Ficha.class, id).getDescricao()).isEqualTo("Alto e calado");
    }

    @Test
    void listaQuantidadesDeProspeccao() throws Exception {
        Long id = criarFicha();
        var dados = como(mestre, get("/api/v1/configuracoes/dados-prospeccao").param("jogoId", jogo.getId().toString()));
        Long dadoId = ((Number) ler(dados, "$[0].id")).longValue();
        como(mestre, post("/api/v1/fichas/{id}/prospeccao/conceder", id)
                .content("{\"dadoProspeccaoConfigId\":%d,\"quantidade\":2}".formatted(dadoId)))
                .andExpect(status().isOk());
        String filtro = "$[?(@.dadoProspeccaoConfigId == %d)]".formatted(dadoId);

        como(jogador, get("/api/v1/fichas/{id}/prospeccao", id)).andExpect(status().isOk())
                .andExpect(jsonPath(filtro + ".quantidade", contains(2)))
                .andExpect(jsonPath(filtro + ".dadoNome", hasSize(1)))
                .andExpect(jsonPath(filtro + ".numeroFaces", hasSize(1)));
        como(criarUsuario("Intruso", "JOGADOR"), get("/api/v1/fichas/{id}/prospeccao", id))
                .andExpect(status().isForbidden());

        como(mestre, delete("/api/v1/configuracoes/dados-prospeccao/{d}", dadoId)).andExpect(status().isConflict());
        entityManager.find(DadoProspeccaoConfig.class, dadoId).delete();
        como(jogador, get("/api/v1/fichas/{id}/prospeccao", id)).andExpect(status().isOk())
                .andExpect(jsonPath(filtro, empty()));
    }

    @Test
    @DisplayName("BE-2: vantagens disponíveis, compra sem saldo, dano sem vida atual e NPC pela API")
    void contratosDePontosEDano() throws Exception {
        Long id = criarFicha();
        como(jogador, get("/api/v1/fichas/{id}/vantagens/disponiveis", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vantagemConfigId").isNumber())
                .andExpect(jsonPath("$[0].motivos").isArray())
                .andExpect(jsonPath("$[0].exclusivaDe.racas").isArray())
                .andExpect(jsonPath("$[0].foraDoPerfil").isBoolean())
                .andExpect(jsonPath("$[0].irregular").value(false));

        var cara = como(mestre, post("/api/v1/configuracoes/vantagens").content(
                "{\"jogoId\":%d,\"nome\":\"Cara Demais\",\"formulaCusto\":\"nivel * 900\",\"nivelMaximo\":2,\"ordemExibicao\":99,\"tipoVantagem\":\"VANTAGEM\"}"
                        .formatted(jogo.getId())))
                .andExpect(status().isCreated());
        Long vantagemId = ((Number) ler(cara, "$.id")).longValue();
        como(jogador, post("/api/v1/fichas/{id}/vantagens", id)
                .content("{\"vantagemConfigId\":%d}".formatted(vantagemId)))
                .andExpect(status().isUnprocessableEntity());

        var previa = como(mestre, post("/api/jogos/{j}/formulas/preview", jogo.getId())
                .content("{\"formula\":\"nivel * 5\",\"tipo\":\"CUSTO_VANTAGEM\",\"valores\":{\"nivel_vantagem\":2}}"))
                .andExpect(status().isOk());
        assertThat(((Number) ler(previa, "$.resultado")).intValue()).isEqualTo(10);

        como(jogador, get("/api/v1/fichas/{id}/resumo", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.origens.vida.origens").isArray());

        var estado = como(jogador, get("/api/v1/fichas/{id}/estado-combate", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.membros[0].perdido").value(false));
        Long membro = ((Number) ler(estado, "$.membros[0].membroCorpoConfigId")).longValue();
        como(jogador, put("/api/v1/fichas/{id}/vida", id)
                .content("{\"membros\":[{\"membroCorpoConfigId\":%d,\"danoRecebido\":1}]}".formatted(membro)))
                .andExpect(status().isOk());

        var npc = como(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Guarda\",\"isNpc\":true}".formatted(jogo.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isNpc").value(true));
        como(mestre, get("/api/v1/fichas/{id}", ((Number) ler(npc, "$.id")).longValue()))
                .andExpect(jsonPath("$.isNpc").value(true));
    }
}
