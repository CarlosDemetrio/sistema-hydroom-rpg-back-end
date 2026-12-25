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

    @Test
    @DisplayName("Excluir AST num jogo novo sem fichas funciona, e os modelos seguem abrindo sem ele")
    void excluirAtributoTiraAsLinhas() throws Exception {
        Long ast = atributo(jogo.getId(), "AST");

        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", ast)).andExpect(status().isNoContent());

        String lista = lista(jogo.getId());
        assertThat(JsonPath.<List<String>>read(lista, "$[*].valoresAtributo[*].atributoAbreviacao"))
                .hasSize(60).doesNotContain("AST");
        sincronizar();
        assertThat(((Number) entityManager.createNativeQuery(
                "select count(*) from npc_dificuldade_atributo where atributo_config_id = " + ast)
                .getSingleResult()).intValue()).isZero();
    }

    @Test
    @DisplayName("Os outros bloqueios continuam, e a recusa não tira linha nenhuma")
    void outroBloqueioContinua() throws Exception {
        Long forca = atributo(jogo.getId(), "FOR");

        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", forca))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(not(containsString("dificuldade"))));

        assertThat(JsonPath.<List<String>>read(lista(jogo.getId()), "$[*].valoresAtributo[*].atributoAbreviacao"))
                .hasSize(70);
    }

    @Test
    @DisplayName("Linha que já aponte para atributo excluído não derruba a consulta")
    void linhaAntigaComAtributoExcluido() throws Exception {
        Long ast = atributo(jogo.getId(), "AST");
        sincronizar();
        entityManager.createNativeQuery("update atributo_config set deleted_at = now() where id = " + ast)
                .executeUpdate();

        String lista = lista(jogo.getId());

        assertThat(nomes(lista)).hasSize(10);
        Number um = JsonPath.read(lista, "$[0].id");
        como(mestre, get(API + "/{id}", um.longValue())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Duplicar e exportar/importar levam as dificuldades sem repetir as de fábrica")
    void duplicarEImportar() throws Exception {
        String original = lista(jogo.getId());
        Number primeira = JsonPath.read(original, "$[0].id");
        como(mestre, put(API + "/{id}", primeira.longValue()).content("{\"descricao\":\"minha\"}"))
                .andExpect(status().isOk());

        String copia = como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Copia %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String daCopia = lista(((Number) JsonPath.read(copia, "$.jogoId")).longValue());
        assertThat(nomes(daCopia)).isEqualTo(nomes(original));
        assertThat(JsonPath.<String>read(daCopia, "$[0].descricao")).isEqualTo("minha");
        assertThat(JsonPath.<List<Integer>>read(daCopia, "$[*].valoresAtributo[*].valorBase")).hasSize(70);

        // jogo com um atributo a menos: o arquivo sai sem as linhas dele
        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", atributo(jogo.getId(), "AST")))
                .andExpect(status().isNoContent());
        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<String>>read(arquivo, "$.dificuldadesNpc[*].valoresAtributo[*].atributoNome"))
                .hasSize(60);
        var destino = criarJogo(mestre, "Destino " + UUID.randomUUID());
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        assertThat(nomes(lista(destino.getId()))).isEqualTo(nomes(original));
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
