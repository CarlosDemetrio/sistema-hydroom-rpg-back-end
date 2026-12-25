package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-86: saída e volta do Mestre")
class UltimoMestreIntegrationTest extends ContratoMvcTestBase {

    private static final String SEM_MESTRE = "não pode sair dele";

    private JogoParticipante doMestre() {
        sincronizar();
        return participanteRepository
                .findByJogoIdAndUsuarioIdAndRole(jogo.getId(), mestre.getId(), RoleJogo.MESTRE).orElseThrow();
    }

    private Usuario segundoMestre() {
        Usuario segundo = criarUsuario("Segundo Mestre", "MESTRE");
        participar(jogo, segundo, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        return segundo;
    }

    private void banirDireto(JogoParticipante participacao) {
        participacao.setStatus(StatusParticipante.BANIDO);
        participanteRepository.save(participacao);
        sincronizar();
    }

    private boolean ativo(Jogo alvo) {
        sincronizar();
        return entityManager.find(Jogo.class, alvo.getId()).getJogoAtivo();
    }

    @Test
    @DisplayName("O único Mestre aprovado não sai nem é banido: 409 e nada muda")
    void ultimoMestreFica() throws Exception {
        Long id = doMestre().getId();
        // Um segundo Mestre que não está aprovado não conta
        participar(jogo, criarUsuario("Mestre pendente", "MESTRE"), RoleJogo.MESTRE, StatusParticipante.PENDENTE);

        como(mestre, delete("/api/v1/jogos/{j}/participantes/{p}", jogo.getId(), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString(SEM_MESTRE)));
        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/banir", jogo.getId(), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString(SEM_MESTRE)));

        assertThat(doMestre().getStatus()).isEqualTo(StatusParticipante.APROVADO);
    }

    @Test
    @DisplayName("Com outro Mestre aprovado, um sai; removido, volta só como Jogador")
    void removidoVoltaComoJogador() throws Exception {
        Usuario segundo = segundoMestre();
        como(segundo, delete("/api/v1/jogos/{j}/participantes/{p}", jogo.getId(), doMestre().getId()))
                .andExpect(status().isNoContent());

        Long pedido = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/participantes/solicitar", jogo.getId()))
                .andExpect(status().isCreated()), "$.id")).longValue();
        como(segundo, put("/api/v1/jogos/{j}/participantes/{p}/aprovar", jogo.getId(), pedido))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("JOGADOR"));

        como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Ativar ou criar jogo não mexe no jogo de onde foi banido, e /ativo responde o dele")
    void jogoDeOndeSaiuNaoEMexido() throws Exception {
        Usuario segundo = segundoMestre();
        banirDireto(doMestre());

        Jogo meu = criarJogo(mestre, "Meu " + UUID.randomUUID());
        assertThat(ativo(meu)).isTrue();
        como(mestre, post("/api/v1/jogos/{j}/ativar", meu.getId())).andExpect(status().isOk());
        assertThat(ativo(jogo)).isTrue();

        como(segundo, post("/api/v1/jogos/{j}/ativar", jogo.getId())).andExpect(status().isOk());
        como(mestre, get("/api/v1/jogos/ativo")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(meu.getId()));
        como(mestre, post("/api/v1/jogos").content("{\"nome\":\"Mais um\"}")).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Mestre banido com papel de Jogador aprovado aparece só como Jogador")
    void papelMostrado() throws Exception {
        segundoMestre();
        participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        banirDireto(doMestre());

        como(mestre, get("/api/v1/jogos/{j}", jogo.getId())).andExpect(jsonPath("$.meuRole").value("JOGADOR"));
        como(mestre, get("/api/v1/jogos")).andExpect(jsonPath("$[0].meuRole").value("JOGADOR"));
        como(mestre, get("/api/v1/jogos/meus"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].isMestre").value(false));
        como(mestre, get("/api/v1/usuarios/me"))
                .andExpect(jsonPath("$.jogos[0].roles", contains("JOGADOR")))
                .andExpect(jsonPath("$.jogos[0].statusParticipacao").value("APROVADO"));
    }

    @Test
    @DisplayName("Mestre banido sem outro papel não aparece como Mestre")
    void soBanidoNaoEMestre() throws Exception {
        segundoMestre();
        banirDireto(doMestre());

        como(mestre, get("/api/v1/jogos/meus")).andExpect(jsonPath("$[0].isMestre").value(false));
        como(mestre, get("/api/v1/usuarios/me"))
                .andExpect(jsonPath("$.jogos[0].roles").isEmpty())
                .andExpect(jsonPath("$.jogos[0].statusParticipacao").value("BANIDO"));
    }
}
