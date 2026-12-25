package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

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

    @Test
    @DisplayName("Sigla acentuada: salva, calcula, aparece nas parcelas e protege o atributo citado")
    void siglaAcentuada() throws Exception {
        Long fe = criar("atributos", ("{\"jogoId\":%d,\"nome\":\"Devocao\",\"abreviacao\":\"FÉ\","
                + "\"ordemExibicao\":90}").formatted(jogo.getId()));
        Long bonus = criar("bonus", corpoBonus("Milagre", "BZZ", "fé * 8"));
        var resposta = como(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Aria\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        Long ficha = ((Number) ler(resposta, "$.id")).longValue();
        como(mestre, put("/api/v1/fichas/{id}/atributos", ficha)
                .content("[{\"atributoConfigId\":%d,\"base\":1}]".formatted(fe)))
                .andExpect(status().isOk());

        String formula = "$.origens.bonus[?(@.configId == %d)].origens[?(@.origem == 'FORMULA')]".formatted(bonus);
        ResultActions resumo = como(mestre, get("/api/v1/fichas/{id}/resumo", ficha)).andExpect(status().isOk());
        resumo.andExpect(jsonPath(formula + ".valor").value(contains(8)))
                .andExpect(jsonPath(formula + ".atributos['FÉ']").value(contains(1)));

        como(mestre, delete(API + "atributos/{id}", fe))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("Milagre")));
    }

    private String corpoBonus(String nome, String sigla, String formula) {
        return "{\"jogoId\":%d,\"nome\":\"%s\",\"sigla\":\"%s\",\"formulaBase\":\"%s\"}"
                .formatted(jogo.getId(), nome, sigla, formula);
    }

    private Long criar(String recurso, String corpo) throws Exception {
        var resposta = como(mestre, post(API + recurso).content(corpo)).andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }
}
