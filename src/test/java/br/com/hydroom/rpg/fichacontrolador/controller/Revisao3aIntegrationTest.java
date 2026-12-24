package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 - condição e acréscimos da revisão")
class Revisao3aIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    private Long criar(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(API + recurso).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private <T> T doNivel(int nivel, String campo) throws Exception {
        var niveis = como(mestre, get(API + "niveis").param("jogoId", jogo.getId().toString()));
        List<T> valores = ler(niveis, "$[?(@.nivel == " + nivel + ")]." + campo);
        return valores.get(0);
    }

    private long xp(int nivel) throws Exception {
        return this.<Number>doNivel(nivel, "xpNecessaria").longValue();
    }

    private long idDoNivel(int nivel) throws Exception {
        return this.<Number>doNivel(nivel, "id").longValue();
    }

    @Test
    @DisplayName("Ficha que cai de nível com os pontos gastos ainda renomeia, ganha XP e retira pontos")
    void quedaDeNivelNaoTrava() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        var criada = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        Long ficha = ((Number) ler(criada, "$.id")).longValue();
        long xpDois = xp(2);
        como(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":%d}".formatted(xpDois)))
                .andExpect(status().isOk());

        var resumo = como(jogador, get("/api/v1/fichas/{f}/resumo", ficha));
        int atributos = ler(resumo, "$.pontosAtributoDisponiveis");
        int aptidoes = ler(resumo, "$.pontosAptidaoDisponiveis");
        Long atributo = ((Number) ler(como(mestre, get(API + "atributos").param("jogoId", jogo.getId().toString())),
                "$[0].id")).longValue();
        Long aptidao = ((Number) ler(como(mestre, get(API + "aptidoes").param("jogoId", jogo.getId().toString())),
                "$[0].id")).longValue();
        String corpoAtributo = "[{\"atributoConfigId\":" + atributo + ",\"base\":%d}]";
        String corpoAptidao = "[{\"aptidaoConfigId\":" + aptidao + ",\"base\":%d}]";
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(corpoAtributo.formatted(atributos)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha).content(corpoAptidao.formatted(aptidoes)))
                .andExpect(status().isOk());

        como(mestre, put(API + "niveis/{n}", idDoNivel(2)).content("{\"xpNecessaria\":%d}".formatted(xpDois + 1)))
                .andExpect(status().isOk());

        como(jogador, get("/api/v1/fichas/{f}", ficha)).andExpect(jsonPath("$.nivel").value(1));
        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"nome\":\"Renomeado\"}"))
                .andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"xp\":%d}".formatted(xpDois - 1)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(corpoAtributo.formatted(atributos - 1)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha).content(corpoAptidao.formatted(aptidoes - 1)))
                .andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":10}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Renomear para o nome ou a sigla de um excluído salva")
    void renomearParaExcluido() throws Exception {
        String nomeado = "\"nome\":\"%s\",\"ordemExibicao\":90";
        renomeia("bonus", criar("bonus", "\"nome\":\"Velho\",\"sigla\":\"VLH\",\"ordemExibicao\":90"),
                criar("bonus", "\"nome\":\"Novo\",\"sigla\":\"NVO\",\"ordemExibicao\":90"),
                "{\"nome\":\"Velho\",\"sigla\":\"VLH\"}");
        renomeia("generos", criar("generos", nomeado.formatted("Velho")),
                criar("generos", nomeado.formatted("Novo")), "{\"nome\":\"Velho\"}");
        renomeia("classes", criar("classes", nomeado.formatted("Velho")),
                criar("classes", nomeado.formatted("Novo")), "{\"nome\":\"velho\"}");
        String atributo = "\"nome\":\"%s\",\"abreviacao\":\"%s\",\"ordemExibicao\":90";
        renomeia("atributos", criar("atributos", atributo.formatted("Velho", "VEL")),
                criar("atributos", atributo.formatted("Novo", "NOV")),
                "{\"nome\":\"Velho\",\"abreviacao\":\"VEL\"}");

        List<Integer> numeros = ler(como(mestre, get(API + "niveis").param("jogoId", jogo.getId().toString())),
                "$[*].nivel");
        int nivel = numeros.stream().mapToInt(Integer::intValue).max().orElseThrow();
        Long ultimo = idDoNivel(nivel);
        long xpFinal = xp(nivel);
        String campos = "\"nivel\":%d,\"xpNecessaria\":%d,\"pontosAtributo\":1,\"pontosAptidao\":1,"
                + "\"limitadorAtributo\":50";
        como(mestre, delete(API + "niveis/{n}", ultimo)).andExpect(status().isNoContent());
        Long outro = criar("niveis", campos.formatted(99, xpFinal + 1000));
        como(mestre, put(API + "niveis/{n}", outro).content("{\"nivel\":%d}".formatted(nivel)))
                .andExpect(status().isOk());
        sincronizar();
    }

    /** Exclui o primeiro e dá ao segundo o nome dele. */
    private void renomeia(String recurso, Long excluido, Long outro, String corpo) throws Exception {
        como(mestre, delete(API + recurso + "/{id}", excluido)).andExpect(status().isNoContent());
        como(mestre, put(API + recurso + "/{id}", outro).content(corpo)).andExpect(status().isOk());
        sincronizar();
    }

    @Test
    @DisplayName("O XP da tabela de níveis cresce com o nível")
    void xpCresceComONivel() throws Exception {
        long um = xp(1);
        long tres = xp(3);
        String esperado = "O XP do nível 2 deve ficar entre %s e %s".formatted(milhar(um), milhar(tres));
        for (long fora : new long[] {um, tres, tres + 500}) {
            como(mestre, put(API + "niveis/{n}", idDoNivel(2)).content("{\"xpNecessaria\":%d}".formatted(fora)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.message").value(esperado));
        }
        como(mestre, put(API + "niveis/{n}", idDoNivel(2)).content("{\"xpNecessaria\":%d}".formatted(um + 1)))
                .andExpect(status().isOk());
        como(mestre, post(API + "niveis").content(("{\"jogoId\":%d,\"nivel\":99,\"xpNecessaria\":5,"
                + "\"pontosAtributo\":1,\"pontosAptidao\":1,\"limitadorAtributo\":50}").formatted(jogo.getId())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("O XP do nível 99 deve ser maior que")));
        // Quem não mexe no XP nem no nível continua editando
        como(mestre, put(API + "niveis/{n}", idDoNivel(2)).content("{\"pontosAtributo\":4}"))
                .andExpect(status().isOk());
        assertThat(xp(2)).isEqualTo(um + 1);
    }

    private String milhar(long valor) {
        return String.format(java.util.Locale.of("pt", "BR"), "%,d", valor);
    }
}
