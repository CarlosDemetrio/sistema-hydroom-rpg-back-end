package br.com.hydroom.rpg.fichacontrolador.service;

import com.jayway.jsonpath.JsonPath;
import br.com.hydroom.rpg.fichacontrolador.controller.ContratoMvcTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-107 - Tabela e valores de NPC por nível, etapa e dificuldade")
class TabelaNpcServiceIntegrationTest extends ContratoMvcTestBase {

    private static final String TABELA = "/api/v1/jogos/{j}/regras/npc-tabela";
    private static final String VALORES = "/api/v1/jogos/{j}/regras/npc-valores";
    private static final String DIFICULDADES = "/api/v1/configuracoes/npc-dificuldades";

    @Test
    @DisplayName("Padrão de fábrica: etapas, atributos e Glória por nível")
    void tabelaDeFabrica() throws Exception {
        String tabela = tabela(jogo.getId());

        assertThat(JsonPath.<List<Integer>>read(tabela, "$.etapas[*].renascimentos"))
                .containsExactly(0, 1, 2, 3, 4, 5, 5, 5, 5, 5, 5);
        assertThat(JsonPath.<List<Integer>>read(tabela, "$.etapas[*].ascensoes"))
                .containsExactly(0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 5);
        celula(tabela, 1, 0, 3, 0);
        celula(tabela, 10, 3, 105, 76);
        celula(tabela, 35, 5, 230, 130);
        celula(tabela, 20, 8, 194, 156);
        celula(tabela, 35, 10, 245, 180);
    }

    @Test
    @DisplayName("Valores sugeridos: divisão pela dificuldade, piso dela e Glória repartida")
    void valoresSugeridos() throws Exception {
        String medio = valores(20, 5, 3, "Médio (Físico)");
        assertThat(atributos(medio)).containsExactly(37, 37, 37, 23, 23, 22, 22);
        // Metade no ataque do foco (B.B.A) e metade na melhor defesa (Bloqueio, no empate)
        assertThat(gloria(medio)).containsExactly(78, 0, 0, 0, 0, 0, 0, 78, 0);
        assertThat(JsonPath.<Boolean>read(medio, "$.segueTabela")).isTrue();
        assertThat(((Number) JsonPath.read(medio, "$.atributoVidaId")).longValue()).isEqualTo(atributo("VIG"));
        assertThat(((Number) JsonPath.read(medio, "$.xpNecessaria")).longValue()).isPositive();

        List<Integer> chefe = atributos(valores(35, 0, 0, "Chefe (Físico)"));
        assertThat(chefe.subList(0, 3)).containsExactly(40, 40, 40);
        assertThat(chefe.subList(3, 7).stream().mapToInt(Integer::intValue).sum()).isEqualTo(97);

        assertThat(atributos(valores(1, 0, 0, "Chefe (Físico)"))).containsExactly(10, 10, 10, 6, 6, 6, 6);
        assertThat(atributos(valores(1, 0, 0, "Médio (Físico)"))).containsExactly(5, 5, 5, 3, 3, 3, 3);
    }

    @Test
    @DisplayName("A dificuldade não multiplica a parte do renascimento; o foco e a defesa mais alta recebem o bônus")
    void parteFixaEDivisao() throws Exception {
        atualizar("Médio (Físico)", "{\"percentual\":200}").andExpect(status().isOk());
        // 3ª ascensão no 20: 125 fixos + 2 x 69 atributos (mais 1 de mínimo em cada um) e 100 + 2 x 56 de Glória
        String dobro = valores(20, 5, 3, "Médio (Físico)");
        assertThat(atributos(dobro).stream().mapToInt(Integer::intValue).sum()).isEqualTo(263 + 7);
        assertThat(gloria(dobro)).containsExactly(106, 0, 0, 0, 0, 0, 0, 106, 0);

        // Foco mágico ataca com B.B.M, e a defesa mais alta (aqui o Reflexo) fica com a outra metade
        sincronizar();
        entityManager.createNativeQuery("update bonus_config set formula_base = 'AGI + nivel * 1.5' where sigla = 'REF' "
                + "and jogo_id = " + jogo.getId()).executeUpdate();
        assertThat(gloria(valores(20, 5, 3, "Médio (Mágico)"))).containsExactly(0, 78, 0, 0, 0, 0, 0, 0, 78);
    }

    @Test
    @DisplayName("Célula mudada vale nos valores e volta com nulo; igual ao padrão não é guardada")
    void celulaMudada() throws Exception {
        salvar(celulaJson(0, 0, 20, "500", "90")).andExpect(status().isOk())
                .andExpect(jsonPath("$.linhas[19].celulas[0].atributos").value(500))
                .andExpect(jsonPath("$.linhas[19].celulas[0].atributosPadrao").value(60))
                .andExpect(jsonPath("$.linhas[19].celulas[0].gloria").value(90));
        assertThat(atributos(valores(20, 0, 0, "Médio (Físico)")).getFirst()).isGreaterThan(60);
        assertThat(gloria(valores(20, 0, 0, "Médio (Físico)")).getFirst()).isEqualTo(45);

        salvar(celulaJson(0, 0, 20, "null", "null")).andExpect(status().isOk())
                .andExpect(jsonPath("$.linhas[19].celulas[0].atributos").value(60));
        assertThat(guardadas()).isNull();

        salvar(celulaJson(0, 0, 20, "60", "3")).andExpect(status().isOk());
        assertThat(guardadas()).isNull();
    }

    @Test
    @DisplayName("Mudar os níveis muda só as células intactas, e voltar ao padrão limpa tudo")
    void niveisEVoltarAoPadrao() throws Exception {
        salvar(celulaJson(0, 0, 10, "50", "null")).andExpect(status().isOk());
        String niveis = como(mestre, get("/api/v1/configuracoes/niveis").param("jogoId", jogo.getId().toString()))
                .andReturn().getResponse().getContentAsString();
        List<Number> primeiro = JsonPath.read(niveis, "$[?(@.nivel == 1)].id");
        como(mestre, put("/api/v1/configuracoes/niveis/{id}", primeiro.getFirst().longValue())
                .content("{\"pontosAtributo\":7}")).andExpect(status().isOk());

        celula(tabela(jogo.getId()), 1, 0, 7, 0);
        celula(tabela(jogo.getId()), 10, 0, 50, 1);
        celula(tabela(jogo.getId()), 11, 0, 37, 2);

        salvarCorpo("{\"voltarAoPadrao\":true}").andExpect(status().isOk());
        celula(tabela(jogo.getId()), 10, 0, 34, 1);
        assertThat(guardadas()).isNull();
    }

    @Test
    @DisplayName("Parte de renascimento desligada: só a etapa inicial e Glória zero")
    void renascimentoDesligado() throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"partes\":{\"RENASCIMENTO\":false}}")).andExpect(status().isOk());

        String tabela = tabela(jogo.getId());

        assertThat(JsonPath.<List<Integer>>read(tabela, "$.etapas[*].renascimentos")).containsExactly(0);
        celula(tabela, 35, 0, 105, 0);
        pedirValores(20, 1, 0, dificuldade("Médio (Físico)")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Percentual 0 devolve os valores fixos em qualquer nível")
    void valoresFixos() throws Exception {
        atualizar("Médio (Físico)", "{\"percentual\":0}").andExpect(status().isOk())
                .andExpect(jsonPath("$.percentual").value(0));

        String valores = valores(35, 5, 5, "Médio (Físico)");

        assertThat(atributos(valores)).containsExactly(5, 5, 5, 3, 3, 3, 3);
        assertThat(gloria(valores)).isEmpty();
        assertThat(JsonPath.<Boolean>read(valores, "$.segueTabela")).isFalse();
    }

    @Test
    @DisplayName("Dificuldade antiga: intacta lê o de fábrica, personalizada lê 0, e 0 gravado continua")
    void percentualEfetivo() throws Exception {
        semPercentual();
        assertThat(JsonPath.<List<Integer>>read(dificuldades(jogo.getId()), "$[*].percentual"))
                .containsExactly(70, 100, 130, 160, 200, 70, 100, 130, 160, 200);
        como(mestre, get("/api/v1/jogos/{j}/pacote-regras", jogo.getId()))
                .andExpect(jsonPath("$.npcDificuldades[1].percentual").value(100));

        atualizar("Médio (Físico)", "{\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":8}]}"
                .formatted(atributo("FOR"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.percentual").value(0));
        atualizar("Chefe (Físico)", "{\"percentual\":0}").andExpect(status().isOk());
        atualizar("Chefe (Físico)", "{\"descricao\":\"x\"}").andExpect(jsonPath("$.percentual").value(0));
    }

    @Test
    @DisplayName("Excluir um atributo não tira as de fábrica da tabela; a mudada pelo Mestre continua personalizada")
    void atributoExcluido() throws Exception {
        semPercentual();
        atualizar("Elite (Físico)", "{\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":9}]}"
                .formatted(atributo("FOR"))).andExpect(status().isOk());
        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", atributo("AST")))
                .andExpect(status().isNoContent());

        assertThat(JsonPath.<List<Integer>>read(dificuldades(jogo.getId()), "$[*].percentual"))
                .containsExactly(70, 100, 130, 0, 200, 70, 100, 130, 160, 200);

        String medio = dificuldades(jogo.getId());
        List<Number> agi = JsonPath.read(medio, "$[1].valoresAtributo[?(@.atributoAbreviacao != 'AGI')].atributoId");
        String valores = agi.stream().map(id -> "{\"atributoId\":%d,\"valorBase\":4}".formatted(id.longValue()))
                .collect(java.util.stream.Collectors.joining(","));
        atualizar("Médio (Físico)", "{\"valoresAtributo\":[" + valores + "]}").andExpect(status().isOk())
                .andExpect(jsonPath("$.percentual").value(0));
    }

    @Test
    @DisplayName("Atributo para no máximo; com tudo zero a divisão é igual")
    void maximoETudoZero() throws Exception {
        salvar(celulaJson(0, 0, 1, "9999", "null")).andExpect(status().isOk());
        assertThat(atributos(valores(1, 0, 0, "Médio (Físico)"))).containsOnly(120);

        salvar(celulaJson(0, 0, 1, "9", "null")).andExpect(status().isOk());
        atualizar("Médio (Físico)", "{\"valoresAtributo\":[],\"percentual\":100}").andExpect(status().isOk());
        assertThat(atributos(valores(1, 0, 0, "Médio (Físico)"))).containsExactly(3, 3, 2, 2, 2, 2, 2);
    }

    @Test
    @DisplayName("Pedido inválido dá 400 sem gravar; outro jogo dá 404; Jogador dá 403")
    void recusas() throws Exception {
        String valida = celulaJson(0, 0, 1, "9", "null");
        for (String errada : List.of(celulaJson(0, 0, 99, "9", "null"), celulaJson(1, 1, 1, "9", "null"),
                celulaJson(0, 0, 2, "10000", "null"), celulaJson(0, 0, 2, "-1", "null"), valida)) {
            salvar(valida + "," + errada).andExpect(status().isBadRequest());
        }
        assertThat(guardadas()).isNull();

        for (String percentual : List.of("5", "9", "1001", "-1")) {
            atualizar("Médio (Físico)", "{\"percentual\":" + percentual + "}").andExpect(status().isBadRequest());
        }
        Long medio = dificuldade("Médio (Físico)");
        pedirValores(99, 0, 0, medio).andExpect(status().isBadRequest());
        pedirValores(1, 1, 1, medio).andExpect(status().isBadRequest());

        var outro = criarJogo(mestre, "Outro " + UUID.randomUUID());
        Number alheia = JsonPath.read(dificuldades(outro.getId()), "$[0].id");
        pedirValores(1, 0, 0, alheia.longValue()).andExpect(status().isNotFound());

        participar(jogo, jogador, br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo.JOGADOR,
                br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.APROVADO);
        como(jogador, get(TABELA, jogo.getId())).andExpect(status().isForbidden());
        como(jogador, put(TABELA, jogo.getId()).content("{}")).andExpect(status().isForbidden());
        como(jogador, get(VALORES, jogo.getId()).param("nivel", "1").param("renascimentos", "0")
                .param("ascensoes", "0").param("dificuldadeId", medio.toString())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Pedir os valores não cria nem altera ficha")
    void naoCriaFicha() throws Exception {
        valores(20, 0, 0, "Médio (Físico)");
        sincronizar();

        assertThat(((Number) entityManager.createNativeQuery("select count(*) from fichas where jogo_id = "
                + jogo.getId()).getSingleResult()).intValue()).isZero();
    }

    @Test
    @DisplayName("Exportar, importar e duplicar levam tabela e percentual; arquivo antigo não mexe")
    void levarJunto() throws Exception {
        salvar(celulaJson(0, 0, 20, "500", "null")).andExpect(status().isOk());
        atualizar("Médio (Físico)", "{\"percentual\":110}").andExpect(status().isOk());
        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Integer>read(arquivo, "$.dificuldadesNpc[1].percentual")).isEqualTo(110);

        String copia = como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Copia %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Long daCopia = ((Number) JsonPath.read(copia, "$.jogoId")).longValue();
        celula(tabela(daCopia), 20, 0, 500, 3);
        assertThat(JsonPath.<Integer>read(dificuldades(daCopia), "$[1].percentual")).isEqualTo(110);

        var destino = criarJogo(mestre, "Destino " + UUID.randomUUID());
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        celula(tabela(destino.getId()), 20, 0, 500, 3);

        var antigo = JsonPath.parse(arquivo);
        antigo.delete("$.regras.tabelaNpc").delete("$.dificuldadesNpc[*].percentual");
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(antigo.jsonString()))
                .andExpect(status().is2xxSuccessful());
        celula(tabela(destino.getId()), 20, 0, 500, 3);
    }

    @Test
    @DisplayName("Na importação, o que é igual ao padrão do destino não é guardado")
    void importarIgualAoPadrao() throws Exception {
        var arquivo = JsonPath.parse(como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andReturn().getResponse().getContentAsString());
        arquivo.put("$.regras", "tabelaNpc", JsonPath.read("[" + celulaJson(0, 0, 10, "30", "1") + ","
                + celulaJson(0, 0, 20, "60", "90") + "," + celulaJson(0, 0, 99, "5", "null") + "]", "$"));

        como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId()).content(arquivo.jsonString()))
                .andExpect(status().is2xxSuccessful());

        String guardado = String.valueOf(guardadas());
        assertThat(JsonPath.<List<Integer>>read(guardado, "$[*].nivel")).containsExactly(20, 99);
        assertThat(JsonPath.<Object>read(guardado, "$[0].atributos")).isNull();
        assertThat(JsonPath.<Integer>read(guardado, "$[0].gloria")).isEqualTo(90);
    }

    private String tabela(Long jogoId) throws Exception {
        return como(mestre, get(TABELA, jogoId)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static void celula(String tabela, int nivel, int etapa, int atributos, int gloria) {
        String caminho = "$.linhas[%d].celulas[%d].".formatted(nivel - 1, etapa);
        assertThat(JsonPath.<Integer>read(tabela, caminho + "atributos")).as(caminho).isEqualTo(atributos);
        assertThat(JsonPath.<Integer>read(tabela, caminho + "gloria")).as(caminho).isEqualTo(gloria);
    }

    private static String celulaJson(int renascimentos, int ascensoes, int nivel, String atributos, String gloria) {
        return "{\"renascimentos\":%d,\"ascensoes\":%d,\"nivel\":%d,\"atributos\":%s,\"gloria\":%s}"
                .formatted(renascimentos, ascensoes, nivel, atributos, gloria);
    }

    private org.springframework.test.web.servlet.ResultActions salvar(String celulas) throws Exception {
        return salvarCorpo("{\"celulas\":[" + celulas + "]}");
    }

    private org.springframework.test.web.servlet.ResultActions salvarCorpo(String corpo) throws Exception {
        return como(mestre, put(TABELA, jogo.getId()).content(corpo));
    }

    private Object guardadas() {
        sincronizar();
        List<?> linhas = entityManager.createNativeQuery(
                "select tabela_npc from regras_jogo where jogo_id = " + jogo.getId()).getResultList();
        return linhas.isEmpty() ? null : linhas.getFirst();
    }

    private void semPercentual() {
        sincronizar();
        entityManager.createNativeQuery("update npc_dificuldade_config set percentual = null").executeUpdate();
    }

    private String dificuldades(Long jogoId) throws Exception {
        return como(mestre, get(DIFICULDADES).param("jogoId", jogoId.toString()))
                .andReturn().getResponse().getContentAsString();
    }

    private Long dificuldade(String nome) throws Exception {
        List<Number> ids = JsonPath.read(dificuldades(jogo.getId()), "$[?(@.nome == '%s')].id".formatted(nome));
        return ids.getFirst().longValue();
    }

    private org.springframework.test.web.servlet.ResultActions atualizar(String nome, String corpo) throws Exception {
        return como(mestre, put(DIFICULDADES + "/{id}", dificuldade(nome)).content(corpo));
    }

    private org.springframework.test.web.servlet.ResultActions pedirValores(
            int nivel, int renascimentos, int ascensoes, Long dificuldadeId) throws Exception {
        return como(mestre, get(VALORES, jogo.getId())
                .param("nivel", String.valueOf(nivel))
                .param("renascimentos", String.valueOf(renascimentos))
                .param("ascensoes", String.valueOf(ascensoes))
                .param("dificuldadeId", dificuldadeId.toString()));
    }

    private String valores(int nivel, int renascimentos, int ascensoes, String nome) throws Exception {
        return pedirValores(nivel, renascimentos, ascensoes, dificuldade(nome)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static List<Integer> atributos(String valores) {
        return JsonPath.read(valores, "$.atributos[*].valor");
    }

    private static List<Integer> gloria(String valores) {
        return JsonPath.read(valores, "$.gloria[*].valor");
    }

    private Long atributo(String sigla) throws Exception {
        String lista = como(mestre, get("/api/v1/configuracoes/atributos").param("jogoId", jogo.getId().toString()))
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(lista, "$[?(@.abreviacao == '%s')].id".formatted(sigla));
        return ids.getFirst().longValue();
    }
}
