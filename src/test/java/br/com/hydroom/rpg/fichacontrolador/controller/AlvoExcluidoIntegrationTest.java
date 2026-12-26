package br.com.hydroom.rpg.fichacontrolador.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Dado antigo: antes da trava de exclusão, um alvo podia ser excluído com efeitos apontando para ele.
 */
@DisplayName("Efeito com alvo excluído não derruba a tela")
class AlvoExcluidoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    @Autowired private JdbcTemplate jdbc;
    @Autowired private JsonMapper json;

    private final List<String> falhas = new ArrayList<>();

    @ParameterizedTest
    @ValueSource(strings = {"ATRIBUTO", "APTIDAO", "BONUS"})
    @DisplayName("Item, vantagem, condição e requisitos respondem, com os outros efeitos presentes")
    void alvoExcluido(String tipo) throws Exception {
        String j = "\"jogoId\":" + jogo.getId();
        String recurso = tipo.equals("APTIDAO") ? "aptidoes" : tipo.equals("BONUS") ? "bonus" : "atributos";
        String campo = tipo.equals("APTIDAO") ? "aptidaoAlvoId" : tipo.equals("BONUS") ? "bonusAlvoId" : "atributoAlvoId";
        String efeitoItem = tipo.equals("BONUS") ? "BONUS_DERIVADO" : "BONUS_" + tipo;
        long alvo = criar(API + recurso, switch (tipo) {
            case "APTIDAO" -> "{" + j + ",\"nome\":\"Zarpar\",\"tipoAptidaoId\":" + primeiro("tipo_aptidao") + "}";
            case "BONUS" -> "{" + j + ",\"nome\":\"Zarpar\",\"sigla\":\"ZAR\",\"formulaBase\":\"1\"}";
            default -> "{" + j + ",\"nome\":\"Zarpar\",\"abreviacao\":\"ZAR\"}";
        });

        long item = criar(API + "itens", "{" + j + ",\"nome\":\"Amuleto\",\"raridadeId\":" + primeiro("raridade_item_configs")
                + ",\"tipoId\":" + primeiro("tipo_item_configs") + ",\"peso\":1,\"nivelMinimo\":1,\"ordemExibicao\":900}");
        criar(API + "itens/" + item + "/efeitos",
                "{\"tipoEfeito\":\"" + efeitoItem + "\",\"" + campo + "\":" + alvo + ",\"valorFixo\":1}");
        criar(API + "itens/" + item + "/efeitos", "{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":5}");

        long vantagem = criar(API + "vantagens", "{" + j + ",\"nome\":\"Dom\",\"nivelMaximo\":3,\"formulaCusto\":\"0\"}");
        String efeitosVantagem = "/api/v1/jogos/" + jogo.getId() + "/configuracoes/vantagens/" + vantagem + "/efeitos";
        criar(efeitosVantagem, "{\"tipoEfeito\":\"" + efeitoItem + "\",\"" + campo + "\":" + alvo + ",\"valorFixo\":1}");
        criar(efeitosVantagem, "{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":3}");

        long exigente = criar(API + "vantagens", "{" + j + ",\"nome\":\"Ofício\",\"nivelMaximo\":3,\"formulaCusto\":\"0\"}");
        long requerente = 0;
        if (!tipo.equals("BONUS")) {
            String chave = tipo.equals("APTIDAO") ? "aptidaoId" : "atributoId";
            criar(API + "vantagens/" + exigente + "/prerequisitos",
                    "{\"tipo\":\"" + tipo + "\",\"" + chave + "\":" + alvo + ",\"valorMinimo\":1}");
            requerente = criar(API + "aptidoes", "{" + j + ",\"nome\":\"Velejar\",\"tipoAptidaoId\":"
                    + primeiro("tipo_aptidao") + ",\"requisitos\":[{\"grupo\":0,\"tipo\":\"" + tipo + "\",\"" + chave
                    + "\":" + alvo + ",\"valorMinimo\":1}]}");
        }

        long condicao = criar(API + "condicoes", "{" + j + ",\"nome\":\"Marcado\",\"cor\":\"#112233\","
                + "\"duracaoTipo\":\"ATE_RETIRAR\",\"efeitos\":[{\"alvo\":\"" + tipo + "\",\"alvoConfigId\":" + alvo
                + ",\"valor\":1},{\"alvo\":\"VIDA\",\"valor\":2}]}");

        long ficha = criar("/api/v1/jogos/" + jogo.getId() + "/fichas", "{" + j + ",\"nome\":\"Herói\"}");
        jdbc.update("update fichas set status = 'ATIVA' where id = ?", ficha);
        sincronizar();
        long linha = criar("/api/v1/fichas/" + ficha + "/itens", "{\"itemConfigId\":" + item + "}");
        exigir("equipar", patch("/api/v1/fichas/{f}/itens/{i}/equipar", ficha, linha));
        criar("/api/v1/fichas/" + ficha + "/vantagens", "{\"vantagemConfigId\":" + vantagem + "}");
        criar("/api/v1/fichas/" + ficha + "/condicoes", "{\"condicaoId\":" + condicao + "}");
        assertThat(falhas).as("preparo").isEmpty();

        jdbc.update("update " + (tipo.equals("APTIDAO") ? "aptidao_config" : tipo.equals("BONUS") ? "bonus_config"
                : "atributo_config") + " set deleted_at = current_timestamp where id = ?", alvo);
        sincronizar();

        String deste = jogo.getId().toString();
        for (String url : List.of("/api/v1/fichas/" + ficha, "/api/v1/fichas/" + ficha + "/resumo",
                "/api/v1/fichas/" + ficha + "/itens", "/api/v1/fichas/" + ficha + "/vantagens",
                "/api/v1/fichas/" + ficha + "/vantagens/disponiveis", "/api/v1/fichas/" + ficha + "/atributos",
                "/api/v1/fichas/" + ficha + "/aptidoes", "/api/v1/fichas/" + ficha + "/condicoes",
                "/api/v1/fichas/" + ficha + "/estado-combate", "/api/v1/jogos/" + deste + "/fichas",
                "/api/v1/jogos/" + deste + "/condicoes/ativas", "/api/v1/jogos/" + deste + "/sessao",
                "/api/v1/jogos/" + deste + "/regras", "/api/v1/jogos/" + deste + "/pacote-regras",
                "/api/v1/jogos/" + deste + "/config/export", API + "itens/" + item,
                API + "itens/" + item + "/efeitos", API + "itens/" + item + "/requisitos", efeitosVantagem,
                API + "vantagens/" + vantagem, API + "vantagens/" + exigente,
                API + "vantagens/" + exigente + "/prerequisitos", API + "condicoes/" + condicao)) {
            exigir(url, get(url));
        }
        for (String url : List.of(API + "itens", API + "vantagens", API + "condicoes", API + "aptidoes")) {
            exigir(url, get(url).param("jogoId", deste).param("size", "500"));
        }
        if (requerente > 0) {
            exigir("aptidão com requisito", get(API + "aptidoes/{id}", requerente));
        }
        exigir("desequipar", patch("/api/v1/fichas/{f}/itens/{i}/desequipar", ficha, linha));
        exigir("equipar de novo", patch("/api/v1/fichas/{f}/itens/{i}/equipar", ficha, linha));
        exigir("item de novo", post("/api/v1/fichas/{f}/itens", ficha).content("{\"itemConfigId\":" + item + "}"));
        assertThat(falhas).isEmpty();

        String detalhe = exigir("item", get(API + "itens/{i}", item));
        assertThat(JsonPath.<List<String>>read(detalhe, "$.efeitos[*].tipoEfeito")).containsExactly("BONUS_VIDA");
        String daVantagem = exigir("efeitos", get(efeitosVantagem));
        // Na vantagem o Mestre continua vendo o efeito quebrado, para poder tirar
        assertThat(JsonPath.<List<String>>read(daVantagem, "$[*].tipoEfeito"))
                .containsExactlyInAnyOrder(efeitoItem, "BONUS_VIDA");
        assertThat(JsonPath.<List<String>>read(daVantagem,
                "$[?(@.tipoEfeito=='" + efeitoItem + "')]." + campo.replace("Id", "Nome")))
                .containsExactly("(excluído)");
        // Nada é apagado do banco
        assertThat(jdbc.queryForObject("select count(*) from item_efeitos where item_config_id = ?",
                Long.class, item)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from vantagem_efeito where vantagem_config_id = ? "
                + "and deleted_at is null", Long.class, vantagem)).isEqualTo(2);
        List<Number> quebrado = JsonPath.read(daVantagem, "$[?(@.tipoEfeito=='" + efeitoItem + "')].id");
        exigir("tirar o efeito quebrado", delete(efeitosVantagem + "/" + quebrado.getFirst()));
        assertThat(falhas).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ATRIBUTO", "APTIDAO"})
    @DisplayName("Requisito com alvo excluído conta como não atendido e bloqueia a compra")
    void requisitoExcluidoBloqueia(String tipo) throws Exception {
        String j = "\"jogoId\":" + jogo.getId();
        String chave = tipo.equals("APTIDAO") ? "aptidaoId" : "atributoId";
        long alvo = tipo.equals("APTIDAO")
                ? criar(API + "aptidoes", "{" + j + ",\"nome\":\"Zarpar\",\"tipoAptidaoId\":" + primeiro("tipo_aptidao") + "}")
                : criar(API + "atributos", "{" + j + ",\"nome\":\"Zarpar\",\"abreviacao\":\"ZAR\"}");
        long vantagem = criar(API + "vantagens", "{" + j + ",\"nome\":\"Ofício\",\"nivelMaximo\":3,\"formulaCusto\":\"0\"}");
        criar(API + "vantagens/" + vantagem + "/prerequisitos",
                "{\"tipo\":\"" + tipo + "\",\"" + chave + "\":" + alvo + ",\"valorMinimo\":50}");
        long ficha = criar("/api/v1/jogos/" + jogo.getId() + "/fichas", "{" + j + ",\"nome\":\"Herói\"}");
        jdbc.update("update " + (tipo.equals("APTIDAO") ? "aptidao_config" : "atributo_config")
                + " set deleted_at = current_timestamp where id = ?", alvo);
        sincronizar();

        String disponiveis = exigir("disponíveis", get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha));
        String desta = "$[?(@.vantagemConfigId==" + vantagem + ")]";
        assertThat(JsonPath.<List<Boolean>>read(disponiveis, desta + ".podeComprar")).containsExactly(false);
        assertThat(JsonPath.<List<String>>read(disponiveis, desta + ".motivos[*]"))
                .contains("Tem um requisito excluído pelo Mestre");
        como(mestre, post("/api/v1/fichas/{f}/vantagens", ficha).content("{\"vantagemConfigId\":" + vantagem + "}"))
                .andExpect(status().isBadRequest());
        sincronizar();
        String cadastro = exigir("requisitos", get(API + "vantagens/{v}/prerequisitos", vantagem));
        assertThat(JsonPath.<List<String>>read(cadastro, "$[*]." + chave.replace("Id", "Nome")))
                .containsExactly("(excluído)");
        assertThat(falhas).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"RACA", "CLASSE", "MEMBRO"})
    @DisplayName("Duas vantagens apontando para a mesma raça, classe ou membro excluído não derrubam o cadastro")
    void duasVantagensMesmoAlvo(String tipo) throws Exception {
        String j = "\"jogoId\":" + jogo.getId();
        boolean membro = tipo.equals("MEMBRO");
        long alvo = membro
                ? criar(API + "membros-corpo", "{" + j + ",\"nome\":\"Cauda\",\"porcentagemVida\":0.1}")
                : criar(API + (tipo.equals("RACA") ? "racas" : "classes"), "{" + j + ",\"nome\":\"Sumida\"}");
        for (String nome : List.of("Dupla um", "Dupla dois")) {
            long vantagem = criar(API + "vantagens", "{" + j + ",\"nome\":\"" + nome
                    + "\",\"nivelMaximo\":3,\"formulaCusto\":\"0\"}");
            if (membro) {
                criar("/api/v1/jogos/" + jogo.getId() + "/configuracoes/vantagens/" + vantagem + "/efeitos",
                        "{\"tipoEfeito\":\"BONUS_VIDA_MEMBRO\",\"membroAlvoId\":" + alvo + ",\"valorFixo\":1}");
            } else {
                criar(API + "vantagens/" + vantagem + "/prerequisitos", "{\"tipo\":\"" + tipo + "\",\""
                        + (tipo.equals("RACA") ? "racaId" : "classeId") + "\":" + alvo + "}");
            }
        }
        jdbc.update("update " + (membro ? "membro_corpo_config" : tipo.equals("RACA") ? "racas" : "classes_personagem")
                + " set deleted_at = current_timestamp where id = ?", alvo);
        sincronizar();
        pacotesProntos.limpar();

        exigir("lista", get(API + "vantagens").param("jogoId", jogo.getId().toString()).param("size", "500"));
        exigir("pacote", get("/api/v1/jogos/{j}/pacote-regras", jogo.getId()));
        assertThat(falhas).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"sem o campo efeitos", "item em uso"})
    @DisplayName("Importação que restaura item tira o efeito cujo alvo não existe mais")
    void importacaoRestaura(String caso) throws Exception {
        String j = "\"jogoId\":" + jogo.getId();
        long alvo = criar(API + "aptidoes", "{" + j + ",\"nome\":\"Zarpar\",\"tipoAptidaoId\":"
                + primeiro("tipo_aptidao") + "}");
        long item = criar(API + "itens", "{" + j + ",\"nome\":\"Amuleto\",\"raridadeId\":" + primeiro("raridade_item_configs")
                + ",\"tipoId\":" + primeiro("tipo_item_configs") + ",\"peso\":1,\"nivelMinimo\":1,\"ordemExibicao\":900}");
        criar(API + "itens/" + item + "/efeitos",
                "{\"tipoEfeito\":\"BONUS_APTIDAO\",\"aptidaoAlvoId\":" + alvo + ",\"valorFixo\":1}");
        criar(API + "itens/" + item + "/efeitos", "{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":5}");
        ObjectNode arquivo = (ObjectNode) json.readTree(
                exigir("exportar", get("/api/v1/jogos/{j}/config/export", jogo.getId())));
        if (caso.equals("item em uso")) {
            long ficha = criar("/api/v1/jogos/" + jogo.getId() + "/fichas", "{" + j + ",\"nome\":\"Herói\"}");
            criar("/api/v1/fichas/" + ficha + "/itens", "{\"itemConfigId\":" + item + "}");
        }
        jdbc.update("update item_configs set deleted_at = current_timestamp where id = ?", item);
        jdbc.update("update aptidao_config set deleted_at = current_timestamp where id = ?", alvo);
        sincronizar();

        for (String lista : List.of("atributos", "aptidoes", "bonus")) {
            arquivo.putArray(lista);
        }
        var doArquivo = arquivo.get("itens").valueStream()
                .filter(i -> i.get("nome").asString().equals("Amuleto")).toList();
        ((ObjectNode) doArquivo.getFirst()).remove("efeitos");
        arquivo.putArray("itens").addAll(doArquivo);
        exigir("importar", post("/api/v1/jogos/{j}/config/import", jogo.getId())
                .content(json.writeValueAsString(arquivo)));
        assertThat(falhas).isEmpty();

        assertThat(jdbc.queryForList("select tipo_efeito from item_efeitos where item_config_id = ?",
                String.class, item)).containsExactly("BONUS_VIDA");
        assertThat(jdbc.queryForObject("select count(*) from item_configs where id = ? and deleted_at is null",
                Long.class, item)).isEqualTo(1);
    }

    private long primeiro(String tabela) {
        return jdbc.queryForObject("select min(id) from " + tabela + " where jogo_id = ?", Long.class, jogo.getId());
    }

    private long criar(String url, String corpo) throws Exception {
        String resposta = exigir("POST " + url, post(url).content(corpo));
        assertThat(falhas).as("preparo").isEmpty();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private String exigir(String nome, MockHttpServletRequestBuilder pedido) throws Exception {
        var resposta = como(mestre, pedido).andReturn().getResponse();
        String corpo = resposta.getContentAsString();
        if (resposta.getStatus() >= 300) {
            falhas.add(nome + " -> " + resposta.getStatus() + " " + corpo.substring(0, Math.min(200, corpo.length())));
        }
        sincronizar();
        return corpo;
    }
}
