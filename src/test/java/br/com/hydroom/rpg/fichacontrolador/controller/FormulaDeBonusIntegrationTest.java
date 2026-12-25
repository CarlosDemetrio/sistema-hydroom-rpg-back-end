package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-55 - Fórmula de bônus")
class FormulaDeBonusIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    @Test
    @DisplayName("'base' não é aceita ao salvar o bônus, porque o cálculo não a fornece")
    void baseNaoEAceita() throws Exception {
        como(mestre, post(API + "bonus").content(corpoBonus("Com Base", "BZZ", "nivel + base")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("base")));
    }

    private String corpoBonus(String nome, String sigla, String formula) {
        return "{\"jogoId\":%d,\"nome\":\"%s\",\"sigla\":\"%s\",\"formulaBase\":\"%s\"}"
                .formatted(jogo.getId(), nome, sigla, formula);
    }
}
