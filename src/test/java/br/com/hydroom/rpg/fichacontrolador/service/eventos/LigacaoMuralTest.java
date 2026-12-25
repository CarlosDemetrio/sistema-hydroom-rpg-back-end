package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Eventos ligados ao mural")
class LigacaoMuralTest extends LigacaoTestBase {

    private static final String TODOS = "jogo/mural [dono, mestre, outro] O Mestre ";

    @Test
    @DisplayName("publicar, editar, fixar e apagar avisam a mesa, sem título nem texto; salvar igual não avisa")
    void mural() throws Exception {
        String base = "/api/v1/jogos/{j}/mural";
        Long aviso = id(mestre, post(base, jogo.getId()).content("{\"titulo\":\"Segredo\",\"conteudo\":\"Texto\"}"));
        assertThat(enviados()).containsExactly(TODOS + "publicou um aviso no mural");

        String novo = "{\"titulo\":\"Outro\",\"conteudo\":\"Texto\"}";
        pedir(mestre, put(base + "/{id}", jogo.getId(), aviso).content(novo));
        assertThat(enviados()).containsExactly(TODOS + "editou um aviso do mural");
        pedir(mestre, put(base + "/{id}", jogo.getId(), aviso).content(novo));
        assertThat(enviados()).isEmpty();

        pedir(mestre, put(base + "/{id}/fixado", jogo.getId(), aviso).content("{\"fixado\":true}"));
        assertThat(enviados()).containsExactly(TODOS + "fixou um aviso no mural");
        pedir(mestre, put(base + "/{id}/fixado", jogo.getId(), aviso).content("{\"fixado\":true}"));
        assertThat(enviados()).isEmpty();
        pedir(mestre, put(base + "/{id}/fixado", jogo.getId(), aviso).content("{\"fixado\":false}"));
        assertThat(enviados()).containsExactly(TODOS + "desafixou um aviso do mural");

        pedir(mestre, delete(base + "/{id}", jogo.getId(), aviso));
        assertThat(enviados()).containsExactly(TODOS + "apagou um aviso do mural");
    }
}
