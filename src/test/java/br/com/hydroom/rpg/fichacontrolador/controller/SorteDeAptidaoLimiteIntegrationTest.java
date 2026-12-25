package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-41 - Sorte de aptidão vai de −999 a 999")
class SorteDeAptidaoLimiteIntegrationTest extends ContratoMvcTestBase {

    private static final String CORPO = "[{\"aptidaoConfigId\":%d,%s}]";

    @Autowired private JdbcTemplate jdbc;

    private Long ficha;
    private Long aptidao;

    @BeforeEach
    void criar() throws Exception {
        ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Sortudo\"}".formatted(jogo.getId()), jogo.getId());
        aptidao = ((Number) ler(como(mestre, get("/api/v1/fichas/{f}/aptidoes", ficha)),
                "$[0].aptidaoConfigId")).longValue();
    }

    @Test
    @DisplayName("Fora da faixa é 400 com o motivo, e nada é gravado; os extremos passam")
    void faixa() throws Exception {
        for (int fora : new int[]{-1000, 1000, 5000}) {
            gravar("\"sorte\":" + fora)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors..*").value("A sorte vai de −999 a 999"));
        }
        for (int dentro : new int[]{-999, 999}) {
            gravar("\"sorte\":" + dentro).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("Ficha com sorte antiga fora da faixa abre, salva o resto e aceita a correção")
    void valorAntigo() throws Exception {
        sincronizar();
        jdbc.update("UPDATE ficha_aptidoes SET sorte = 5000 WHERE ficha_id = ? AND aptidao_config_id = ?",
                ficha, aptidao);

        como(mestre, get("/api/v1/fichas/{f}/aptidoes", ficha)).andExpect(status().isOk());
        gravar("\"base\":0").andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.aptidaoConfigId == %d)].sorte".formatted(aptidao)).value(5000));
        gravar("\"sorte\":3").andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions gravar(String campo) throws Exception {
        return como(mestre, put("/api/v1/fichas/{f}/aptidoes", ficha).content(CORPO.formatted(aptidao, campo)));
    }
}
