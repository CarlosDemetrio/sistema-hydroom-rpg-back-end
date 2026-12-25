package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@DisplayName("Tags de NPC não saem pelo canal de eventos")
class TagsDeNpcSemEventoTest extends LigacaoTestBase {

    @Test
    @DisplayName("Criar com tags não leva o texto no aviso; trocar as tags não avisa ninguém")
    void semAviso() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"nome\":\"Alvo\",\"visivelGlobalmente\":true,\"tags\":[\"vilão secreto\"]}"));
        assertThat(enviados()).isNotEmpty().noneMatch(e -> e.contains("secreto"));

        pedir(mestre, put("/api/v1/fichas/{id}/tags", npc).content("{\"tags\":[\"outro segredo\"]}"));
        assertThat(enviados()).isEmpty();
    }
}
