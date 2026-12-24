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

        como(mestre, delete("/api/v1/configuracoes/dados-prospeccao/{d}", dadoId)).andExpect(status().isNoContent());
        como(jogador, get("/api/v1/fichas/{id}/prospeccao", id)).andExpect(status().isOk())
                .andExpect(jsonPath(filtro, empty()));
    }
}
