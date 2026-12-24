package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 - Limpar campo opcional, pré-requisito repetido e raridade em uso")
class LimparOpcionalIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    private Long criar(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(API + recurso).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    /** Preenchido no cadastro; no PUT, nulo (ou ausente, o formulário manda tudo) apaga. */
    private void limpa(String recurso, Long id, String... campos) throws Exception {
        for (String campo : campos) {
            como(mestre, get(API + recurso + "/{id}", id)).andExpect(jsonPath("$." + campo).isNotEmpty());
        }
        como(mestre, put(API + recurso + "/{id}", id).content("{}")).andExpect(status().isOk());
        for (String campo : campos) {
            como(mestre, get(API + recurso + "/{id}", id)).andExpect(jsonPath("$." + campo).value(nullValue()));
        }
    }

    private Long raridade(String extras) throws Exception {
        return criar("raridades-item", "\"nome\":\"Rara BE3\",\"cor\":\"#112233\",\"podeJogadorAdicionar\":true,"
                + "\"ordemExibicao\":90" + extras);
    }

    private Long tipo(String extras) throws Exception {
        return criar("tipos-item", "\"nome\":\"Tipo BE3\",\"categoria\":\"ARMA\",\"ordemExibicao\":90" + extras);
    }

    @Test
    void numerosOpcionaisDeAtributo() throws Exception {
        Long id = criar("atributos", "\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\",\"valorMinimo\":1,"
                + "\"valorMaximo\":9,\"ordemExibicao\":90");
        limpa("atributos", id, "valorMinimo", "valorMaximo");
        como(mestre, get(API + "atributos/{id}", id)).andExpect(jsonPath("$.abreviacao").value("ZEL"));
    }

    @Test
    void camposOpcionaisDeItemTipoERaridade() throws Exception {
        Long raridade = raridade(",\"bonusAtributoMin\":1,\"bonusAtributoMax\":2,"
                + "\"bonusDerivadoMin\":1,\"bonusDerivadoMax\":2");
        limpa("raridades-item", raridade,
                "bonusAtributoMin", "bonusAtributoMax", "bonusDerivadoMin", "bonusDerivadoMax");

        Long tipo = tipo(",\"subcategoria\":\"ESPADA\"");
        limpa("tipos-item", tipo, "subcategoria");

        Long item = criar("itens", ("\"nome\":\"Item BE3\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,"
                + "\"valor\":10,\"duracaoPadrao\":5,\"nivelMinimo\":3,\"ordemExibicao\":90").formatted(raridade, tipo));
        limpa("itens", item, "valor", "duracaoPadrao");
        como(mestre, get(API + "itens/{id}", item)).andExpect(jsonPath("$.nivelMinimo").value(3));
    }

    @Test
    void preRequisitoDeRacaOuClasseRepetido() throws Exception {
        Long van = criar("vantagens", "\"nome\":\"Van BE3\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,"
                + "\"tipoVantagem\":\"VANTAGEM\",\"ordemExibicao\":90");
        Long raca = criar("racas", "\"nome\":\"Raca BE3\",\"ordemExibicao\":90");
        Long classe = criar("classes", "\"nome\":\"Classe BE3\",\"ordemExibicao\":90");
        for (String corpo : new String[] {"{\"tipo\":\"RACA\",\"racaId\":%d}".formatted(raca),
                "{\"tipo\":\"CLASSE\",\"classeId\":%d}".formatted(classe)}) {
            como(mestre, post(API + "vantagens/{v}/prerequisitos", van).content(corpo))
                    .andExpect(status().isCreated());
            como(mestre, post(API + "vantagens/{v}/prerequisitos", van).content(corpo))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message", containsString("já")));
        }
    }

    @Test
    void raridadeUsadaEmItemDeFicha() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long raridade = raridade("");
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        Long ficha = ((Number) ler(resposta, "$.id")).longValue();
        como(mestre, post("/api/v1/fichas/{f}/itens/customizado", ficha)
                .content("{\"nome\":\"Amuleto\",\"raridadeId\":%d,\"peso\":1,\"quantidade\":1}".formatted(raridade)))
                .andExpect(status().isCreated());

        como(mestre, delete(API + "raridades-item/{id}", raridade))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Heroi")));
    }
}
