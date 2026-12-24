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

@DisplayName("CT-15 - status HTTP de erros do cliente")
class ErrosHttpIntegrationTest extends ContratoMvcTestBase {

    private void esperar(org.springframework.test.web.servlet.ResultActions r, int codigo) throws Exception {
        r.andExpect(status().is(codigo))
                .andExpect(jsonPath("$.status").value(codigo))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void jsonInvalido() throws Exception {
        esperar(como(mestre, post("/api/v1/jogos").content("{nome")), 400);
    }

    @Test
    void parametroAusente() throws Exception {
        esperar(como(mestre, get("/api/v1/configuracoes/classes")), 400);
    }

    @Test
    void tipoErrado() throws Exception {
        esperar(como(mestre, get("/api/v1/jogos/abc")), 400);
    }

    @Test
    void rotaInexistente() throws Exception {
        esperar(como(mestre, get("/api/v1/nao-existe")), 404);
    }

    @Test
    void verboErrado() throws Exception {
        esperar(como(mestre, patch("/api/v1/jogos")), 405);
    }
}
