package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-24A: contrato das regras do jogo")
class RegrasJogoControllerTest extends ContratoMvcTestBase {

    private static final String URL = "/api/v1/jogos/{id}/regras";

    @BeforeEach
    void entrarNoJogo() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
    }

    @Test
    void getDevolveTudoLigadoNumJogoNovo() throws Exception {
        como(jogador, get(URL, jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.usaDanoPorMembro").value(true))
                .andExpect(jsonPath("$.danoMembroAfetaVidaTotal").value(true))
                .andExpect(jsonPath("$.partes.PESO_CARGA").value(true))
                .andExpect(jsonPath("$.partes.DURABILIDADE").value(true))
                .andExpect(jsonPath("$.partes.DANO_MEMBRO").value(true))
                .andExpect(jsonPath("$.partes.ESSENCIA").value(true))
                .andExpect(jsonPath("$.partes.AMEACA").value(true))
                .andExpect(jsonPath("$.partes.PROSPECCAO").value(true))
                .andExpect(jsonPath("$.partes.APTIDOES").value(true))
                .andExpect(jsonPath("$.partes.HABILIDADES").value(true));
    }

    @Test
    void putMudaSoOQueVeioEDevolveORetrato() throws Exception {
        como(mestre, put(URL, jogo.getId()).content("{\"partes\":{\"DANO_MEMBRO\":false}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usaDanoPorMembro").value(false))
                .andExpect(jsonPath("$.partes.DANO_MEMBRO").value(false))
                .andExpect(jsonPath("$.partes.ESSENCIA").value(true));
        como(mestre, put(URL, jogo.getId()).content("{\"danoMembroAfetaVidaTotal\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.danoMembroAfetaVidaTotal").value(false))
                .andExpect(jsonPath("$.partes.DANO_MEMBRO").value(false));
    }

    @Test
    void chaveDesconhecidaEh400() throws Exception {
        como(mestre, put(URL, jogo.getId()).content("{\"partes\":{\"MURAL\":false}}"))
                .andExpect(status().isBadRequest());
        como(mestre, get(URL + "/efeito", jogo.getId()).param("parte", "MURAL"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void efeitoDizQuantosPersonagensUsam() throws Exception {
        como(mestre, get(URL + "/efeito", jogo.getId()).param("parte", "ESSENCIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parte").value("ESSENCIA"))
                .andExpect(jsonPath("$.personagens").value(0))
                .andExpect(jsonPath("$.mensagem").value("Ninguém usa ainda."));
    }

    @Test
    void jogadorNaoMudaNemVeEfeito() throws Exception {
        como(jogador, put(URL, jogo.getId()).content("{\"partes\":{\"ESSENCIA\":false}}"))
                .andExpect(status().isForbidden());
        como(jogador, get(URL + "/efeito", jogo.getId()).param("parte", "ESSENCIA"))
                .andExpect(status().isForbidden());
    }

    @Test
    void quemNaoParticipaNaoLeNemMuda() throws Exception {
        var outroMestre = criarUsuario("Outro Mestre", "MESTRE");
        criarJogo(outroMestre, "Outro jogo");
        como(outroMestre, get(URL, jogo.getId())).andExpect(status().isForbidden());
        como(outroMestre, put(URL, jogo.getId()).content("{}")).andExpect(status().isForbidden());

        var pendente = criarUsuario("Pendente", "JOGADOR");
        participar(jogo, pendente, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        como(pendente, get(URL, jogo.getId())).andExpect(status().isForbidden());

        var banido = criarUsuario("Banido", "JOGADOR");
        participar(jogo, banido, RoleJogo.JOGADOR, StatusParticipante.BANIDO);
        como(banido, get(URL, jogo.getId())).andExpect(status().isForbidden());
    }
}
