package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-42 - XP, renascimentos, nível de atributo e dano por membro têm limite")
class LimitesDaFichaIntegrationTest extends ContratoMvcTestBase {

    private static final String XP = "O XP vai de 0 a 999.999.999.999";
    private static final String RENASCIMENTOS = "Os renascimentos vão de 0 a 999.999";
    private static final String NIVEL = "O nível do atributo vai de 0 a 999.999";
    private static final String DANO = "O dano no membro vai de 0 a 999.999";

    @Autowired private JdbcTemplate jdbc;

    private Long ficha;
    private Long atributo;
    private Long membro;

    @BeforeEach
    void criar() throws Exception {
        // NPC: sem o teto de atributo do nível, que esconderia o limite
        ficha = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Colosso\",\"semLimiteDePontos\":true}".formatted(jogo.getId()), jogo.getId());
        como(mestre, get("/api/v1/fichas/{f}/atributos", ficha)).andExpect(status().isOk());
        atributo = jdbc.queryForObject("SELECT MIN(atributo_config_id) FROM ficha_atributos WHERE ficha_id = ?",
                Long.class, ficha);
        membro = jdbc.queryForObject("SELECT MIN(membro_corpo_config_id) FROM ficha_vida_membros WHERE ficha_id = ?",
                Long.class, ficha);
    }

    @Test
    @DisplayName("XP editado: fora da faixa é 400 com o limite; baixar até zero segue permitido")
    void xpEditado() throws Exception {
        for (long fora : new long[]{-1, 1_000_000_000_000L, Long.MAX_VALUE}) {
            recusado(editar("\"xp\":" + fora), XP);
        }
        for (long dentro : new long[]{999_999_999_999L, 500, 0}) {
            editar("\"xp\":" + dentro).andExpect(status().isOk()).andExpect(jsonPath("$.xp").value(dentro));
        }
    }

    @Test
    @DisplayName("Renascimentos: fora da faixa é 400 com o limite; os extremos recalculam a ficha")
    void renascimentos() throws Exception {
        for (int fora : new int[]{-1, 1_000_000, Integer.MAX_VALUE}) {
            recusado(editar("\"renascimentos\":" + fora), RENASCIMENTOS);
        }
        for (int dentro : new int[]{999_999, 0}) {
            editar("\"renascimentos\":" + dentro).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("XP concedido: a soma não passa do limite")
    void xpConcedido() throws Exception {
        recusado(conceder(Long.MAX_VALUE), XP);
        conceder(999_999_999_000L).andExpect(status().isOk());
        recusado(conceder(1_000), XP);
        conceder(999).andExpect(status().isOk());
        conceder(-1).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, ficha))
                .isEqualTo(999_999_999_999L);
    }

    @Test
    @DisplayName("Nível de atributo: acima do limite é 400; o extremo recalcula a ficha")
    void nivelDeAtributo() throws Exception {
        for (int fora : new int[]{1_000_000, Integer.MAX_VALUE}) {
            recusado(atributos("\"nivel\":" + fora), NIVEL);
        }
        atributos("\"nivel\":999999").andExpect(status().isOk());
    }

    @Test
    @DisplayName("Dano por membro: acima do limite é 400; o extremo entra")
    void danoPorMembro() throws Exception {
        for (int fora : new int[]{1_000_000, Integer.MAX_VALUE}) {
            recusado(vida(fora), DANO);
        }
        vida(999_999).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Valor antigo acima do limite: abre, salva o resto mesmo reenviado e aceita a correção")
    void valorAntigo() throws Exception {
        sincronizar();
        jdbc.update("UPDATE fichas SET xp = 5000000000000, renascimentos = 5000000 WHERE id = ?", ficha);
        jdbc.update("UPDATE ficha_atributos SET nivel = 5000000 WHERE ficha_id = ? AND atributo_config_id = ?",
                ficha, atributo);
        jdbc.update("UPDATE ficha_vida_membros SET dano_recebido = 2147483647 WHERE ficha_id = ?", ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 1 WHERE ficha_id = ?", ficha);

        como(mestre, get("/api/v1/fichas/{f}", ficha)).andExpect(status().isOk());
        editar("\"nome\":\"Outro\",\"xp\":5000000000000,\"renascimentos\":5000000").andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Outro"));
        atributos("\"base\":1,\"nivel\":5000000").andExpect(status().isOk());
        vida(Integer.MAX_VALUE).andExpect(status().isOk());

        // Curar o membro devolve vida; a conta não pode dar a volta e zerá-la
        vida(0).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", Integer.class, ficha))
                .isPositive();
        atributos("\"nivel\":3").andExpect(status().isOk());
        editar("\"xp\":10,\"renascimentos\":1").andExpect(status().isOk());
    }

    private void recusado(ResultActions resposta, String limite) throws Exception {
        resposta.andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(limite));
    }

    private ResultActions editar(String campos) throws Exception {
        return enviar("/api/v1/fichas/{f}", "{" + campos + "}");
    }

    private ResultActions conceder(long xp) throws Exception {
        return enviar("/api/v1/fichas/{f}/xp", "{\"xp\":" + xp + "}");
    }

    private ResultActions atributos(String campos) throws Exception {
        return enviar("/api/v1/fichas/{f}/atributos", "[{\"atributoConfigId\":%d,%s}]".formatted(atributo, campos));
    }

    private ResultActions vida(int dano) throws Exception {
        return enviar("/api/v1/fichas/{f}/vida",
                "{\"membros\":[{\"membroCorpoConfigId\":%d,\"danoRecebido\":%d}]}".formatted(membro, dano));
    }

    private ResultActions enviar(String caminho, String corpo) throws Exception {
        ResultActions resposta = como(mestre, put(caminho, ficha).content(corpo));
        // Uma recusa desfaz a transação de verdade; aqui ela é a do teste, então o não gravado sai da sessão
        if (resposta.andReturn().getResponse().getStatus() >= 400) {
            entityManager.clear();
        } else {
            sincronizar();
        }
        return resposta;
    }
}
