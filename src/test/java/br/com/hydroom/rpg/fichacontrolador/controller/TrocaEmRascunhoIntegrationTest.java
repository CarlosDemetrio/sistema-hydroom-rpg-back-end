package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 A2b - trocar de classe no rascunho com os pontos gastos")
class TrocaEmRascunhoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    private Long criar(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(API + recurso).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long primeiro(String recurso) throws Exception {
        return ((Number) ler(como(mestre, get(API + recurso).param("jogoId", jogo.getId().toString())), "$[0].id"))
                .longValue();
    }

    @Test
    @DisplayName("A troca é aceita, o saldo fica negativo e só concluir é recusado, até retirar")
    void trocaNoRascunho() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long rica = criar("classes", "\"nome\":\"Rica\",\"ordemExibicao\":90");
        Long pobre = criar("classes", "\"nome\":\"Pobre\",\"ordemExibicao\":91");
        como(mestre, post(API + "classes/{c}/pontos-config", rica)
                .content("{\"nivel\":1,\"pontosAtributo\":4,\"pontosVantagem\":0}"))
                .andExpect(status().isCreated());
        String corpo = "{\"jogoId\":%d,\"nome\":\"Heroi\",\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,"
                + "\"indoleId\":%d,\"presencaId\":%d}";
        var criada = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(corpo.formatted(
                jogo.getId(), criar("racas", "\"nome\":\"Livre\",\"ordemExibicao\":90"), rica,
                primeiro("generos"), primeiro("indoles"), primeiro("presencas"))))
                .andExpect(status().isCreated());
        Long ficha = ((Number) ler(criada, "$.id")).longValue();

        int pontos = ler(como(jogador, get("/api/v1/fichas/{f}/resumo", ficha)), "$.pontosAtributoDisponiveis");
        String atributos = "[{\"atributoConfigId\":" + primeiro("atributos") + ",\"base\":%d}]";
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(atributos.formatted(pontos)))
                .andExpect(status().isOk());

        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(pobre)))
                .andExpect(status().isOk());
        como(jogador, get("/api/v1/fichas/{f}/resumo", ficha))
                .andExpect(jsonPath("$.pontosAtributoDisponiveis").value(-4));
        preencherAparencia(ficha);
        como(jogador, put("/api/v1/fichas/{f}/completar", ficha))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", is("Faltam 4 pontos de atributo.")));

        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(atributos.formatted(pontos - 4)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/completar", ficha)).andExpect(status().isOk());

        // Fora do rascunho nada muda: a troca que deixaria devendo continua recusada
        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(rica)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(atributos.formatted(pontos)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(pobre)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Concluir diz quanto retirar de aptidão")
    void concluirComAptidaoAMais() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        var criada = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(
                ("{\"jogoId\":%d,\"nome\":\"Heroi\",\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,"
                        + "\"indoleId\":%d,\"presencaId\":%d}").formatted(jogo.getId(), primeiro("racas"),
                        criar("classes", "\"nome\":\"Neutra\",\"ordemExibicao\":90"), primeiro("generos"),
                        primeiro("indoles"), primeiro("presencas"))))
                .andExpect(status().isCreated());
        Long ficha = ((Number) ler(criada, "$.id")).longValue();
        int pontos = ler(como(jogador, get("/api/v1/fichas/{f}/resumo", ficha)), "$.pontosAptidaoDisponiveis");
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha).content(
                "[{\"aptidaoConfigId\":%d,\"base\":%d}]".formatted(primeiro("aptidoes"), pontos)))
                .andExpect(status().isOk());
        for (Integer nivel : this.<java.util.List<Integer>>ler(como(mestre,
                get(API + "niveis").param("jogoId", jogo.getId().toString())), "$[?(@.nivel <= 1)].id")) {
            como(mestre, put(API + "niveis/{n}", nivel).content("{\"pontosAptidao\":0}")).andExpect(status().isOk());
        }

        preencherAparencia(ficha);
        como(jogador, put("/api/v1/fichas/{f}/completar", ficha))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", is("Faltam " + pontos + " pontos de aptidão.")));
    }
}
