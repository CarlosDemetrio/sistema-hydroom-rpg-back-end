package br.com.hydroom.rpg.fichacontrolador.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-58 - Jogo nasce com dificuldades de NPC")
class NpcDificuldadePadraoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/npc-dificuldades";

    @Test
    @DisplayName("Jogo novo tem os 10 modelos da tabela, por foco")
    void jogoNovoTemDezModelos() throws Exception {
        String lista = lista(jogo.getId());

        assertThat(nomes(lista)).containsExactly(
                "Fácil (Físico)", "Médio (Físico)", "Difícil (Físico)", "Elite (Físico)", "Chefe (Físico)",
                "Fácil (Mágico)", "Médio (Mágico)", "Difícil (Mágico)", "Elite (Mágico)", "Chefe (Mágico)");
        int[][] tabela = {{3, 2}, {5, 3}, {7, 4}, {9, 5}, {10, 6}};
        List<String> fisico = List.of("FOR", "AGI", "VIG");
        List<String> magico = List.of("SAB", "INT", "INTU");
        for (int i = 0; i < 10; i++) {
            List<String> foco = i < 5 ? fisico : magico;
            assertThat(JsonPath.<String>read(lista, "$[%d].foco".formatted(i))).isEqualTo(i < 5 ? "FISICO" : "MAGICO");
            List<String> siglas = JsonPath.read(lista, "$[%d].valoresAtributo[*].atributoAbreviacao".formatted(i));
            assertThat(siglas).containsExactlyInAnyOrder("FOR", "AGI", "VIG", "SAB", "INT", "INTU", "AST");
            for (String sigla : siglas) {
                List<Integer> valor = JsonPath.read(lista,
                        "$[%d].valoresAtributo[?(@.atributoAbreviacao == '%s')].valorBase".formatted(i, sigla));
                assertThat(valor).containsExactly(tabela[i % 5][foco.contains(sigla) ? 0 : 1]);
            }
        }
    }

    private String lista(Long jogoId) throws Exception {
        return como(mestre, get(API).param("jogoId", jogoId.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static List<String> nomes(String lista) {
        return JsonPath.read(lista, "$[*].nome");
    }

    private Long atributo(Long jogoId, String sigla) throws Exception {
        String lista = como(mestre, get("/api/v1/configuracoes/atributos").param("jogoId", jogoId.toString()))
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(lista, "$[?(@.abreviacao == '%s')].id".formatted(sigla));
        return ids.get(0).longValue();
    }
}
