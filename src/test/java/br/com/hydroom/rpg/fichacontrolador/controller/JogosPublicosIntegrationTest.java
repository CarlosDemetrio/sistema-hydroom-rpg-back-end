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

@DisplayName("CT-06 - descoberta de jogos")
class JogosPublicosIntegrationTest extends ContratoMvcTestBase {

    private final String url = "/api/v1/jogos/publicos";

    @Test
    void listaSoJogosSemParticipacaoComMestreETotal() throws Exception {
        participar(jogo, criarUsuario("Aprovado", "JOGADOR"), RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participar(jogo, criarUsuario("Pendente", "JOGADOR"), RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        String filtro = "$[?(@.id == %d)]".formatted(jogo.getId());

        como(jogador, get(url)).andExpect(status().isOk())
                .andExpect(jsonPath(filtro + ".nome", contains(jogo.getNome())))
                .andExpect(jsonPath(filtro + ".nomeMestre", contains("Mestre Contrato")))
                .andExpect(jsonPath(filtro + ".totalJogadores", contains(1)));
        como(mestre, get(url)).andExpect(jsonPath(filtro, empty()));

        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        como(jogador, get(url)).andExpect(jsonPath(filtro, empty()));
    }

    @Test
    void jogoExcluidoNaoAparece() throws Exception {
        como(mestre, delete("/api/v1/jogos/{id}", jogo.getId())).andExpect(status().isNoContent());
        como(jogador, get(url)).andExpect(jsonPath("$[?(@.id == %d)]".formatted(jogo.getId()), empty()));
    }

    @Test
    @DisplayName("Mostra o nome do Mestre aprovado, nunca o do banido")
    void mestreBanidoNaoDaNome() throws Exception {
        participar(jogo, criarUsuario("Segundo Mestre", "MESTRE"), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        sincronizar();
        entityManager.createQuery("UPDATE JogoParticipante p SET p.status = :banido WHERE p.usuario.id = :quem")
                .setParameter("banido", StatusParticipante.BANIDO).setParameter("quem", mestre.getId())
                .executeUpdate();
        entityManager.clear();

        como(criarUsuario("Visitante", "JOGADOR"), get("/api/v1/jogos/publicos"))
                .andExpect(jsonPath("$[?(@.id == %d)].nomeMestre".formatted(jogo.getId()),
                        org.hamcrest.Matchers.contains("Segundo Mestre")));

        entityManager.createQuery("UPDATE JogoParticipante p SET p.status = :banido WHERE p.jogo.id = :jogo")
                .setParameter("banido", StatusParticipante.BANIDO).setParameter("jogo", jogo.getId())
                .executeUpdate();
        entityManager.clear();

        como(criarUsuario("Outro visitante", "JOGADOR"), get("/api/v1/jogos/publicos"))
                .andExpect(jsonPath("$[?(@.id == %d)].nomeMestre".formatted(jogo.getId()),
                        org.hamcrest.Matchers.contains(org.hamcrest.Matchers.nullValue())));
    }
}
