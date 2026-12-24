package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-27 - Tipo da vantagem na criação")
class VantagemSemTipoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/vantagens";

    private String corpo(String nome, String extra) {
        return "{\"jogoId\":%d,\"nome\":\"%s\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"ordemExibicao\":90%s}"
                .formatted(jogo.getId(), nome, extra);
    }

    @Test
    @DisplayName("Sem tipoVantagem, nasce como VANTAGEM")
    void semTipoAssumeVantagem() throws Exception {
        como(mestre, post(API).content(corpo("Sem tipo", "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoVantagem").value("VANTAGEM"));
    }

    @Test
    @DisplayName("INSOLITUS informado continua INSOLITUS")
    void tipoInformadoVale() throws Exception {
        como(mestre, post(API).content(corpo("Insólita", ",\"tipoVantagem\":\"INSOLITUS\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoVantagem").value("INSOLITUS"));
    }

    @Test
    @DisplayName("Tipo que não existe dá 400")
    void tipoInvalidoDa400() throws Exception {
        como(mestre, post(API).content(corpo("Errada", ",\"tipoVantagem\":\"OUTRA\"")))
                .andExpect(status().isBadRequest());
    }
}
