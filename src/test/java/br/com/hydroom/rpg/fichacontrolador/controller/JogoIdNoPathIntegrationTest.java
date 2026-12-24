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

@DisplayName("CT-04 - jogoId vem do path")
class JogoIdNoPathIntegrationTest extends ContratoMvcTestBase {

    @Test
    void criarCategoriaSemJogoIdNoCorpo() throws Exception {
        como(mestre, post("/api/jogos/{j}/config/categorias-vantagem", jogo.getId())
                .content("{\"nome\":\"Categoria CT04\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void criarPontosVantagemSemJogoIdNoCorpo() throws Exception {
        como(mestre, post("/api/jogos/{j}/config/pontos-vantagem", jogo.getId())
                .content("{\"nivel\":90,\"pontosGanhos\":3}"))
                .andExpect(status().isCreated());
    }
}
