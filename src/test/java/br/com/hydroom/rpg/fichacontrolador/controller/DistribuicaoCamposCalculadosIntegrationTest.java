package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** O que é calculado (outros, classe) não vem do cliente; sorte só o Mestre muda. */
@DisplayName("QA BE-2 - Distribuição de atributos e aptidões")
class DistribuicaoCamposCalculadosIntegrationTest extends ContratoMvcTestBase {

    private static final String ATRIBUTOS = "/api/v1/fichas/{f}/atributos";
    private static final String APTIDOES = "/api/v1/fichas/{f}/aptidoes";

    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void participante() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
    }

    @Test
    @DisplayName("Raça com penalidade: devolver a lista recebida responde 200 e preserva o bônus")
    void jogadorDevolveAListaComPenalidadeDeRaca() throws Exception {
        Long raca = criarEObterId("/api/v1/configuracoes/racas",
                "{\"jogoId\":%d,\"nome\":\"Atlas QA\",\"ordemExibicao\":90}".formatted(jogo.getId()));
        Long atributo = ((Number) ler(como(mestre, get("/api/v1/configuracoes/atributos")
                .param("jogoId", jogo.getId().toString())), "$[0].id")).longValue();
        como(mestre, post("/api/v1/configuracoes/racas/{r}/bonus-atributos", raca)
                .content("{\"atributoId\":%d,\"bonus\":-3}".formatted(atributo)))
                .andExpect(status().isCreated());
        Long ficha = criarFicha(",\"racaId\":" + raca);

        List<Map<String, Object>> recebida = ler(como(jogador, get(ATRIBUTOS, ficha)), "$");
        assertThat(outros(recebida, atributo)).isEqualTo(-3);

        como(jogador, put(ATRIBUTOS, ficha).content(json.writeValueAsString(recebida))).andExpect(status().isOk());
        assertThat(outros(ler(como(jogador, get(ATRIBUTOS, ficha)), "$"), atributo)).isEqualTo(-3);

        como(jogador, put(ATRIBUTOS, ficha)
                .content("[{\"atributoConfigId\":%d,\"outros\":50}]".formatted(atributo)))
                .andExpect(status().isOk());
        assertThat(outros(ler(como(jogador, get(ATRIBUTOS, ficha)), "$"), atributo)).isEqualTo(-3);
    }

    @Test
    @DisplayName("Sorte e classe de aptidão: jogador não grava; o Mestre muda só a sorte")
    void sorteEClasseDeAptidao() throws Exception {
        Long ficha = criarFicha("");
        Long aptidao = ((Number) ler(como(jogador, get(APTIDOES, ficha)), "$[0].aptidaoConfigId")).longValue();
        String corpo = "[{\"aptidaoConfigId\":" + aptidao + ",\"sorte\":%d,\"classe\":99}]";
        String linha = "$[?(@.aptidaoConfigId == " + aptidao + ")].";

        como(jogador, put(APTIDOES, ficha).content(corpo.formatted(99))).andExpect(status().isOk());
        como(jogador, get(APTIDOES, ficha))
                .andExpect(jsonPath(linha + "sorte").value(0))
                .andExpect(jsonPath(linha + "classe").value(0));

        como(mestre, put(APTIDOES, ficha).content(corpo.formatted(4))).andExpect(status().isOk());
        como(jogador, get(APTIDOES, ficha))
                .andExpect(jsonPath(linha + "sorte").value(4))
                .andExpect(jsonPath(linha + "classe").value(0));

        como(jogador, put(APTIDOES, ficha).content(corpo.formatted(-7))).andExpect(status().isOk());
        como(jogador, get(APTIDOES, ficha)).andExpect(jsonPath(linha + "sorte").value(4));

        como(mestre, put(APTIDOES, ficha).content(corpo.formatted(-2))).andExpect(status().isOk());
        como(jogador, get(APTIDOES, ficha)).andExpect(jsonPath(linha + "sorte").value(-2));
    }

    @Test
    @DisplayName("Base negativa responde 400 com o motivo, não 500")
    void baseNegativaRespondeComMotivo() throws Exception {
        Long ficha = criarFicha("");
        Long atributo = ((Number) ler(como(jogador, get(ATRIBUTOS, ficha)), "$[0].atributoConfigId")).longValue();
        Long aptidao = ((Number) ler(como(jogador, get(APTIDOES, ficha)), "$[0].aptidaoConfigId")).longValue();

        como(jogador, put(ATRIBUTOS, ficha)
                .content("[{\"atributoConfigId\":%d,\"base\":-1}]".formatted(atributo)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("base não pode ser negativo")));
        como(jogador, put(APTIDOES, ficha)
                .content("[{\"aptidaoConfigId\":%d,\"base\":-1}]".formatted(aptidao)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("base não pode ser negativo")));
    }

    private int outros(List<Map<String, Object>> lista, Long atributo) {
        return lista.stream()
                .filter(a -> ((Number) a.get("atributoConfigId")).longValue() == atributo)
                .map(a -> ((Number) a.get("outros")).intValue())
                .findFirst().orElseThrow();
    }

    private Long criarFicha(String extra) throws Exception {
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"%s}".formatted(jogo.getId(), extra)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }
}
