package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Tags de NPC só chegam ao Mestre")
class TagsDeNpcVazamentoTest extends ContratoMvcTestBase {

    private static final String SEGREDO = "vilão secreto";

    private Long npc;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        npc = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"nome\":\"Alvo\",\"visivelGlobalmente\":true,\"tags\":[\"" + SEGREDO + "\",\"Porto\"]}",
                jogo.getId());
    }

    @Test
    @DisplayName("O Mestre vê as tags na lista de NPCs e na ficha")
    void mestreVe() throws Exception {
        assertThat(corpo(mestre, get("/api/v1/jogos/{j}/npcs", jogo.getId()))).contains(SEGREDO, "Porto");
        como(mestre, get("/api/v1/fichas/{id}", npc)).andExpect(jsonPath("$.tags[0]").value(SEGREDO))
                .andExpect(jsonPath("$.tags[1]").value("Porto"));
    }

    @Test
    @DisplayName("O Jogador não recebe o texto, com o NPC visível e com os números liberados")
    void jogadorNaoVe() throws Exception {
        semSegredo(jogador);
        como(mestre, post("/api/v1/fichas/{id}/visibilidade", npc)
                .content("{\"jogadoresIds\":[%d]}".formatted(jogador.getId()))).andExpect(status().isOk());
        como(jogador, get("/api/v1/fichas/{id}", npc)).andExpect(jsonPath("$.status").isNotEmpty());
        semSegredo(jogador);
    }

    @Test
    @DisplayName("Mestre de outro jogo que joga neste também não recebe")
    void mestreDeOutroJogo() throws Exception {
        Usuario visitante = mestreQueJogaAqui();
        semSegredo(visitante);
        como(mestre, post("/api/v1/fichas/{id}/visibilidade", npc)
                .content("{\"jogadoresIds\":[%d]}".formatted(visitante.getId()))).andExpect(status().isOk());
        semSegredo(visitante);
    }

    @Test
    @DisplayName("Trocar as tags: limpa, apaga com lista vazia e exige a lista")
    void trocar() throws Exception {
        como(mestre, put("/api/v1/fichas/{id}/tags", npc)
                .content("{\"tags\":[\" Cidade   X \",\"cidade x\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags.length()").value(1))
                .andExpect(jsonPath("$.tags[0]").value("Cidade X"));
        como(mestre, put("/api/v1/fichas/{id}/tags", npc).content("{\"tags\":[]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags").isEmpty());
        como(mestre, put("/api/v1/fichas/{id}/tags", npc).content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Só o Mestre do jogo grava, e só em NPC")
    void quemGrava() throws Exception {
        String pedido = "{\"tags\":[\"x\"]}";
        como(jogador, put("/api/v1/fichas/{id}/tags", npc).content(pedido)).andExpect(status().isForbidden());
        como(mestreQueJogaAqui(), put("/api/v1/fichas/{id}/tags", npc).content(pedido))
                .andExpect(status().isForbidden());

        Long personagem = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId()), jogo.getId());
        String recusa = corpo(mestre, put("/api/v1/fichas/{id}/tags", personagem).content(pedido));
        assertThat(recusa).contains("Só NPCs têm tags.");
        como(mestre, get("/api/v1/fichas/{id}", personagem)).andExpect(jsonPath("$.tags").doesNotExist());
    }

    @Test
    @DisplayName("Tag inválida na criação não deixa NPC pela metade")
    void criacaoInvalida() throws Exception {
        String tags = IntStream.range(0, 21).mapToObj(i -> "\"t" + i + "\"").collect(Collectors.joining(","));
        como(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"nome\":\"Meio\",\"tags\":[" + tags + "]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.tags").value("Use no máximo 20 tags."));
        assertThat(corpo(mestre, get("/api/v1/jogos/{j}/npcs", jogo.getId()))).doesNotContain("Meio");
    }

    @Test
    @DisplayName("Duplicar NPC leva as tags, e o Jogador continua sem ver")
    void duplicar() throws Exception {
        String corpo = corpo(mestre, post("/api/v1/fichas/{id}/duplicar", npc)
                .content("{\"novoNome\":\"Cópia\",\"manterJogador\":false}"));
        Number copia = JsonPath.read(corpo, "$.fichaId");

        como(mestre, get("/api/v1/fichas/{id}", copia.longValue()))
                .andExpect(jsonPath("$.tags[0]").value(SEGREDO));
        como(mestre, patch("/api/v1/fichas/{id}/visibilidade/global", copia.longValue())
                .content("{\"visivelGlobalmente\":true}")).andExpect(status().isOk());
        assertThat(corpo(jogador, get("/api/v1/jogos/{j}/fichas", jogo.getId()))).doesNotContain(SEGREDO);
    }

    private Usuario mestreQueJogaAqui() {
        Usuario visitante = criarUsuario("Mestre de fora", "MESTRE");
        criarJogo(visitante, "Outro jogo");
        participar(jogo, visitante, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        return visitante;
    }

    /** O corpo inteiro, não só o campo. */
    private void semSegredo(Usuario quem) throws Exception {
        for (var pedido : List.of(get("/api/v1/jogos/{j}/fichas", jogo.getId()),
                get("/api/v1/fichas/{id}", npc))) {
            String visto = corpo(quem, pedido);
            assertThat(visto).contains("Alvo").doesNotContain(SEGREDO, "Porto");
            Object tags = JsonPath.read(visto, visto.startsWith("[") ? "$[0].tags" : "$.tags");
            assertThat(tags).isNull();
        }
    }

    private String corpo(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        return como(quem, pedido).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
