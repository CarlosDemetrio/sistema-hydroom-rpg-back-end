package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("QA-91 - excluir jogo não tranca ninguém fora")
class ExclusaoJogoIntegrationTest extends ContratoMvcTestBase {

    private void esperarAcessoSemJogos() throws Exception {
        for (var usuario : new br.com.hydroom.rpg.fichacontrolador.model.Usuario[]{mestre, jogador}) {
            como(usuario, get("/api/v1/usuarios/me")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.jogos", hasSize(0)));
            como(usuario, get("/api/v1/jogos/meus")).andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Test
    void excluirJogoEncerraAsParticipacoes() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        como(mestre, delete("/api/v1/jogos/{id}", jogo.getId())).andExpect(status().isNoContent());
        sincronizar();

        assertThat(participanteRepository.findByJogoId(jogo.getId())).isEmpty();
        esperarAcessoSemJogos();
    }

    @Test
    void quemJaEstavaPresoVoltaAEntrar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        entityManager.find(Jogo.class, jogo.getId()).delete();

        esperarAcessoSemJogos();
    }
}
