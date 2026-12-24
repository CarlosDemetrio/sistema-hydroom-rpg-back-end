package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("CT-14 - Mestre e Jogador no mesmo jogo")
class DoisPapeisParticipacaoIntegrationTest extends ContratoMvcTestBase {

    private final String url = "/api/v1/jogos/{j}/participantes/";

    @Test
    void meuStatusRetornaAParticipacaoDeJogador() throws Exception {
        participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        como(mestre, get(url + "meu-status", jogo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("JOGADOR"));
    }

    @Test
    void meuStatusDoMestreSemPapelDeJogadorNaoMuda() throws Exception {
        como(mestre, get(url + "meu-status", jogo.getId())).andExpect(jsonPath("$.role").value("MESTRE"));
    }

    @Test
    void cancelarSolicitacaoCancelaSoOPapelDeJogador() throws Exception {
        participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        como(mestre, delete(url + "minha-solicitacao", jogo.getId())).andExpect(status().isNoContent());
        como(mestre, get(url + "meu-status", jogo.getId())).andExpect(jsonPath("$.role").value("MESTRE"));
    }
}
