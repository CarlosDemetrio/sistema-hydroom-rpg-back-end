package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** No PUT, texto vazio apaga o campo opcional e nulo mantém. Obrigatório não pode ficar vazio. */
@DisplayName("CT-43 - Texto vazio apaga, nulo mantém")
class TextoOpcionalIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    private final List<String> falhas = new ArrayList<>();

    private String antigo(String recurso) {
        return "/api/jogos/%d/config/%s".formatted(jogo.getId(), recurso);
    }

    private Long criar(String url, String campos) throws Exception {
        var resposta = como(mestre, post(url).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andReturn().getResponse();
        assertThat(resposta.getStatus()).as(url + " " + resposta.getContentAsString()).isEqualTo(201);
        return ((Number) com.jayway.jsonpath.JsonPath.read(resposta.getContentAsString(), "$.id")).longValue();
    }

    private int enviar(String url, Long id, String campo, String valor) throws Exception {
        String json = "{\"%s\":%s}".formatted(campo, valor == null ? "null" : "\"" + valor + "\"");
        return como(mestre, put(url + "/{id}", id).content(json)).andReturn().getResponse().getStatus();
    }

    private Object valorAtual(String url, Long id, String campo) throws Exception {
        return ler(como(mestre, get(url + "/{id}", id)), "$." + campo);
    }

    private void apagaEMantem(String url, Long id, String... campos) throws Exception {
        for (String campo : campos) {
            Object antes = valorAtual(url, id, campo);
            enviar(url, id, campo, null);
            if (antes == null || !antes.equals(valorAtual(url, id, campo))) {
                falhas.add(url + " " + campo + ": nulo não manteve " + antes);
            }
            int status = enviar(url, id, campo, "");
            Object depois = valorAtual(url, id, campo);
            if (status != 200 || depois != null) {
                falhas.add(url + " " + campo + ": vazio não apagou (" + status + ", ficou '" + depois + "')");
            }
        }
    }

    private void recusaVazio(String url, Long id, String... campos) throws Exception {
        for (String campo : campos) {
            Object antes = valorAtual(url, id, campo);
            for (String vazio : new String[] {"", "     "}) {
                int status = enviar(url, id, campo, vazio);
                Object depois = valorAtual(url, id, campo);
                if ((status != 400 && status != 422) || !antes.equals(depois)) {
                    falhas.add(url + " " + campo + ": aceitou '" + vazio + "' (" + status + ", ficou '" + depois + "')");
                }
            }
        }
    }

    private Long primeiro(String url, String caminho) throws Exception {
        return ((Number) ler(como(mestre, get(url).param("jogoId", jogo.getId().toString())), caminho)).longValue();
    }

    @Test
    void configuracoesDeNomeEDescricao() throws Exception {
        Long tipo = criar(API + "tipos-aptidao", "\"nome\":\"Tipo BE3\",\"descricao\":\"d\",\"ordemExibicao\":90");
        apagaEMantem(API + "tipos-aptidao", tipo, "descricao");
        recusaVazio(API + "tipos-aptidao", tipo, "nome");

        String[][] casos = {
                {"aptidoes", "\"tipoAptidaoId\":" + tipo + ","},
                {"classes", ""}, {"racas", ""}, {"generos", ""}, {"indoles", ""}, {"presencas", ""},
                {"dados-prospeccao", "\"numeroFaces\":7,"}};
        for (String[] caso : casos) {
            Long id = criar(API + caso[0], caso[1] + "\"nome\":\"Nome BE3\",\"descricao\":\"d\",\"ordemExibicao\":90");
            apagaEMantem(API + caso[0], id, "descricao");
            recusaVazio(API + caso[0], id, "nome");
        }
        Long membro = criar(API + "membros-corpo", "\"nome\":\"Cauda\",\"porcentagemVida\":0.1,\"ordemExibicao\":90");
        recusaVazio(API + "membros-corpo", membro, "nome");
        assertThat(falhas).isEmpty();
    }

    @Test
    void atributoBonusCategoriaEVantagem() throws Exception {
        Long atributo = criar(API + "atributos", "\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\",\"descricao\":\"d\","
                + "\"formulaImpeto\":\"total * 2\",\"descricaoImpeto\":\"i\",\"ordemExibicao\":90");
        apagaEMantem(API + "atributos", atributo, "descricao", "formulaImpeto", "descricaoImpeto");
        recusaVazio(API + "atributos", atributo, "nome", "abreviacao");

        Long bonus = criar(API + "bonus", "\"nome\":\"Bonus BE3\",\"sigla\":\"BZZ\",\"descricao\":\"d\","
                + "\"formulaBase\":\"nivel\",\"ordemExibicao\":90");
        apagaEMantem(API + "bonus", bonus, "descricao", "formulaBase");
        recusaVazio(API + "bonus", bonus, "nome", "sigla");

        String categorias = antigo("categorias-vantagem");
        Long categoria = criar(categorias, "\"nome\":\"Cat BE3\",\"descricao\":\"d\",\"cor\":\"#112233\"");
        apagaEMantem(categorias, categoria, "descricao", "cor");
        recusaVazio(categorias, categoria, "nome");

        Long vantagem = criar(API + "vantagens", "\"nome\":\"Van BE3\",\"sigla\":\"VZZ\",\"descricao\":\"d\","
                + "\"descricaoEfeito\":\"e\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"tipoVantagem\":\"VANTAGEM\",\"ordemExibicao\":90");
        apagaEMantem(API + "vantagens", vantagem, "descricao", "sigla", "descricaoEfeito");
        recusaVazio(API + "vantagens", vantagem, "nome", "formulaCusto");
        if (enviar(API + "vantagens", vantagem, "sigla", "X") != 400) {
            falhas.add("vantagem: sigla de 1 caractere deve responder 400");
        }
        assertThat(falhas).isEmpty();
    }

    @Test
    void habilidadeItensEDificuldadeDeNpc() throws Exception {
        String habilidades = antigo("habilidades");
        Long habilidade = criar(habilidades,
                "\"nome\":\"Hab BE3\",\"descricao\":\"d\",\"danoEfeito\":\"e\",\"ordemExibicao\":90");
        apagaEMantem(habilidades, habilidade, "descricao", "danoEfeito");
        recusaVazio(habilidades, habilidade, "nome");

        Long raridade = criar(API + "raridades-item", "\"nome\":\"Rara BE3\",\"cor\":\"#112233\","
                + "\"podeJogadorAdicionar\":true,\"descricao\":\"d\",\"ordemExibicao\":90");
        apagaEMantem(API + "raridades-item", raridade, "descricao");
        recusaVazio(API + "raridades-item", raridade, "nome", "cor");

        Long tipo = criar(API + "tipos-item",
                "\"nome\":\"Tipo BE3\",\"categoria\":\"ARMA\",\"descricao\":\"d\",\"ordemExibicao\":90");
        apagaEMantem(API + "tipos-item", tipo, "descricao");
        recusaVazio(API + "tipos-item", tipo, "nome");

        Long item = criar(API + "itens", ("\"nome\":\"Item BE3\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,"
                + "\"nivelMinimo\":1,\"propriedades\":\"p\",\"descricao\":\"d\",\"ordemExibicao\":90")
                .formatted(raridade, tipo));
        apagaEMantem(API + "itens", item, "descricao", "propriedades");
        recusaVazio(API + "itens", item, "nome");

        Long atributo = primeiro(API + "atributos", "$[0].id");
        Long npc = criar(API + "npc-dificuldades", ("\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"descricao\":\"d\","
                + "\"ordemExibicao\":90,\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":5}]").formatted(atributo));
        apagaEMantem(API + "npc-dificuldades", npc, "descricao");
        recusaVazio(API + "npc-dificuldades", npc, "nome");
        assertThat(falhas).isEmpty();
    }
}
