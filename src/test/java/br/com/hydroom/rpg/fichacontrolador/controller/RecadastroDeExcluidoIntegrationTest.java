package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 - Recadastrar o que foi excluído")
class RecadastroDeExcluidoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    private Long criar(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(API + recurso).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private void excluir(String recurso, Long id) throws Exception {
        como(mestre, delete(API + recurso + "/{id}", id)).andExpect(status().isNoContent());
    }

    private Long vincular(String url, String corpo, Object... vars) throws Exception {
        var resposta = como(mestre, post(url, vars).content(corpo)).andExpect(status().is2xxSuccessful());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long primeiro(String recurso) throws Exception {
        return ((Number) ler(como(mestre, get(API + recurso).param("jogoId", jogo.getId().toString())), "$[0].id"))
                .longValue();
    }

    @Test
    @DisplayName("Dificuldade de NPC recadastrada fica com os valores novos")
    void dificuldadeDeNpcFicaComOsValoresNovos() throws Exception {
        var atributos = como(mestre, get(API + "atributos").param("jogoId", jogo.getId().toString()));
        Long um = ((Number) ler(atributos, "$[0].id")).longValue();
        Long dois = ((Number) ler(atributos, "$[1].id")).longValue();
        String campos = "\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"ordemExibicao\":90,\"valoresAtributo\":[%s]";
        String valor = "{\"atributoId\":%d,\"valorBase\":%d}";
        Long id = criar("npc-dificuldades", campos.formatted(valor.formatted(um, 5)));
        excluir("npc-dificuldades", id);

        Long novo = criar("npc-dificuldades",
                campos.formatted(valor.formatted(um, 8) + "," + valor.formatted(dois, 3)));

        var lido = como(mestre, get(API + "npc-dificuldades/{id}", novo)).andExpect(status().isOk());
        List<Integer> valores = ler(lido, "$.valoresAtributo[*].valorBase");
        assertThat(valores).containsExactlyInAnyOrder(8, 3);
    }

    @Test
    @DisplayName("Vantagem, classe, raça e item voltam sem os vínculos antigos")
    void naoTrazVinculosAntigos() throws Exception {
        String vantagem = "\"nome\":\"%s\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,"
                + "\"tipoVantagem\":\"VANTAGEM\",\"ordemExibicao\":90";
        Long atributo = primeiro("atributos");
        Long requisito = criar("vantagens", vantagem.formatted("Requisito BE3"));
        Long van = criar("vantagens", vantagem.formatted("Van BE3"));
        vincular("/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos",
                "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d,\"valorFixo\":1}".formatted(atributo),
                jogo.getId(), van);
        vincular(API + "vantagens/{v}/prerequisitos",
                "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(requisito), van);
        excluir("vantagens", van);
        Long vanNova = criar("vantagens", vantagem.formatted("Van BE3"));
        como(mestre, get(API + "vantagens/{v}", vanNova)).andExpect(jsonPath("$.efeitos", hasSize(0)));
        como(mestre, get(API + "vantagens/{v}/prerequisitos", vanNova)).andExpect(jsonPath("$", hasSize(0)));

        String nomeado = "\"nome\":\"%s\",\"ordemExibicao\":90";
        Long classe = criar("classes", nomeado.formatted("Classe BE3"));
        Long bonus = primeiro("bonus");
        vincular(API + "classes/{c}/bonus", "{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(bonus), classe);
        excluir("classes", classe);
        Long classeNova = criar("classes", nomeado.formatted("Classe BE3"));
        como(mestre, get(API + "classes/{c}", classeNova)).andExpect(jsonPath("$.bonusConfig", hasSize(0)));
        vincular(API + "classes/{c}/bonus", "{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(bonus), classeNova);

        Long raca = criar("racas", nomeado.formatted("Raca BE3"));
        vincular(API + "racas/{r}/bonus-atributos",
                "{\"atributoId\":%d,\"bonus\":1}".formatted(atributo), raca);
        excluir("racas", raca);
        Long racaNova = criar("racas", nomeado.formatted("Raca BE3"));
        como(mestre, get(API + "racas/{r}", racaNova)).andExpect(jsonPath("$.bonusAtributos", hasSize(0)));

        Long raridade = primeiro("raridades-item");
        Long tipo = primeiro("tipos-item");
        String item = "\"nome\":\"Item BE3\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1,"
                .formatted(raridade, tipo) + "\"ordemExibicao\":90";
        Long itemId = criar("itens", item);
        vincular(API + "itens/{i}/efeitos",
                "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d,\"valorFixo\":1}".formatted(atributo),
                itemId);
        vincular(API + "itens/{i}/requisitos", "{\"tipo\":\"NIVEL\",\"valorMinimo\":2}", itemId);
        excluir("itens", itemId);
        Long itemNovo = criar("itens", item);
        como(mestre, get(API + "itens/{i}/efeitos", itemNovo)).andExpect(jsonPath("$", hasSize(0)));
        como(mestre, get(API + "itens/{i}/requisitos", itemNovo)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Aptidão recadastrada volta sem as condições antigas")
    void aptidaoVoltaSemCondicoes() throws Exception {
        String campos = "\"nome\":\"Apt BE64\",\"ordemExibicao\":90,\"tipoAptidaoId\":" + primeiro("tipos-aptidao");
        Long id = criar("aptidoes", campos + ",\"requisitos\":[{\"grupo\":0,\"tipo\":\"NIVEL\",\"valorMinimo\":2}]");
        excluir("aptidoes", id);

        Long novo = criar("aptidoes", campos);

        como(mestre, get(API + "aptidoes/{id}", novo)).andExpect(jsonPath("$.requisitos", hasSize(0)));
    }

    @Test
    @DisplayName("Só a sigla igual não reaproveita o excluído; o nome igual, sim")
    void soOMesmoNomeReaproveita() throws Exception {
        String bonus = "\"nome\":\"%s\",\"sigla\":\"BZZ\",\"ordemExibicao\":90";
        Long antigo = criar("bonus", bonus.formatted("Antigo BE3"));
        excluir("bonus", antigo);

        Long outro = criar("bonus", bonus.formatted("Outro BE3"));
        assertThat(outro).isNotEqualTo(antigo);
        excluir("bonus", outro);

        assertThat(criar("bonus", bonus.formatted("Antigo BE3"))).isEqualTo(antigo);
    }

    @Test
    @DisplayName("O 409 cita até três nomes e quantos faltam")
    void mensagemCitaOsNomes() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long genero = criar("generos", "\"nome\":\"Genero BE3\",\"ordemExibicao\":90");
        for (String nome : new String[] {"Edu", "Aria", "Dora", "Brom", "Caio"}) {
            como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                    .content("{\"jogoId\":%d,\"nome\":\"%s\",\"generoId\":%d}".formatted(jogo.getId(), nome, genero)))
                    .andExpect(status().isCreated());
        }

        como(mestre, delete(API + "generos/{id}", genero))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("5 fichas (Aria, Brom, Caio e mais 2)")));
    }
}
