package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 - Fichas acompanham a configuração")
class RecalculoAoMudarConfigIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";
    private static final String CABECALHO = "X-Fichas-Recalculadas";

    @BeforeEach
    void participante() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
    }

    @Test
    @DisplayName("R21: vida e essência acima do total gravam o total")
    void vidaEEssenciaAcimaDoTotal() throws Exception {
        Long ficha = criarFicha();
        var antes = como(jogador, get("/api/v1/fichas/{f}/resumo", ficha));
        Integer vida = ler(antes, "$.vidaTotal");
        Integer essencia = ler(antes, "$.essenciaTotal");

        como(jogador, put("/api/v1/fichas/{f}/vida", ficha)
                .content("{\"vidaAtual\":999,\"essenciaAtual\":999,\"membros\":[]}"))
                .andExpect(status().isOk());

        como(jogador, get("/api/v1/fichas/{f}/resumo", ficha))
                .andExpect(jsonPath("$.vidaAtual").value(vida))
                .andExpect(jsonPath("$.essenciaAtual").value(essencia));
    }

    @Test
    @DisplayName("R22: o que o Mestre cria aparece na ficha sem gravar nada, fora nas mortas e abandonadas")
    void configuracaoNovaApareceNaFicha() throws Exception {
        Long viva = criarFicha();
        Long morta = criarFicha();
        Long abandonada = criarFicha();
        mudarStatus(morta, "MORTA");
        mudarStatus(abandonada, "ABANDONADA");
        Long tipo = ((Number) ler(como(mestre, get(API + "tipos-aptidao").param("jogoId", jogo.getId().toString())),
                "$[0].id")).longValue();

        Long atributo = criarRecalculando("atributos", "\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\"");
        Long aptidao = criarRecalculando("aptidoes", "\"nome\":\"Apt BE3\",\"tipoAptidaoId\":" + tipo);
        criarRecalculando("bonus", "\"nome\":\"Bonus BE3\",\"sigla\":\"BZZ\"");
        criarRecalculando("membros-corpo", "\"nome\":\"Cauda\",\"porcentagemVida\":0.1");

        como(jogador, get("/api/v1/fichas/{f}/atributos", viva))
                .andExpect(jsonPath("$[*].atributoConfigId").value(hasItem(atributo.intValue())));
        como(jogador, get("/api/v1/fichas/{f}/aptidoes", viva))
                .andExpect(jsonPath("$[*].aptidaoConfigId").value(hasItem(aptidao.intValue())));
        como(jogador, get("/api/v1/fichas/{f}/resumo", viva))
                .andExpect(jsonPath("$.bonusTotais", hasKey("Bonus BE3")));
        como(jogador, get("/api/v1/fichas/{f}/estado-combate", viva))
                .andExpect(content().string(containsString("Cauda")));
        for (Long parada : List.of(morta, abandonada)) {
            como(jogador, get("/api/v1/fichas/{f}/atributos", parada))
                    .andExpect(jsonPath("$[*].atributoConfigId").value(not(hasItem(atributo.intValue()))));
        }
    }

    @Test
    @DisplayName("Mudar a tabela de níveis refaz o nível pelo XP, menos nas fichas mortas")
    void mudarNivelRefazONivelPeloXp() throws Exception {
        var niveis = como(mestre, get(API + "niveis").param("jogoId", jogo.getId().toString()));
        Long nivelDois = ((Number) ler(niveis, "$[?(@.nivel == 2)].id", 0)).longValue();
        Integer xpDois = ler(niveis, "$[?(@.nivel == 2)].xpNecessaria", 0);
        Long viva = criarFicha();
        Long morta = criarFicha();
        for (Long ficha : List.of(viva, morta)) {
            como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"xp\":%d}".formatted(xpDois)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nivel").value(2));
        }
        mudarStatus(morta, "MORTA");

        como(mestre, put(API + "niveis/{n}", nivelDois).content("{\"xpNecessaria\":%d}".formatted(xpDois + 1)))
                .andExpect(status().isOk())
                .andExpect(header().string(CABECALHO, "1"));
        nivel(viva, 1);
        nivel(morta, 2);
        como(jogador, put("/api/v1/fichas/{f}", viva).content("{\"nome\":\"Segue salvando\"}"))
                .andExpect(status().isOk());

        como(mestre, put(API + "niveis/{n}", nivelDois).content("{\"xpNecessaria\":%d}".formatted(xpDois)))
                .andExpect(status().isOk());
        nivel(viva, 2);

        como(mestre, delete(API + "niveis/{n}", nivelDois)).andExpect(status().isNoContent())
                .andExpect(header().string(CABECALHO, "1"));
        nivel(viva, 1);

        como(mestre, post(API + "niveis").content(("{\"jogoId\":%d,\"nivel\":2,\"xpNecessaria\":%d,"
                + "\"pontosAtributo\":3,\"pontosAptidao\":3,\"limitadorAtributo\":50}")
                .formatted(jogo.getId(), xpDois)))
                .andExpect(status().isCreated())
                .andExpect(header().string(CABECALHO, "1"));
        nivel(viva, 2);
    }

    private <T> T ler(org.springframework.test.web.servlet.ResultActions resultado, String caminho, int posicao)
            throws Exception {
        List<T> itens = ler(resultado, caminho);
        return itens.get(posicao);
    }

    private void nivel(Long ficha, int esperado) throws Exception {
        como(mestre, get("/api/v1/fichas/{f}", ficha)).andExpect(jsonPath("$.nivel").value(esperado));
    }

    private void mudarStatus(Long ficha, String status) {
        sincronizar();
        entityManager.createQuery("update Ficha f set f.status = :status where f.id = :id")
                .setParameter("status", br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus.valueOf(status))
                .setParameter("id", ficha)
                .executeUpdate();
    }

    private Long criarRecalculando(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(API + recurso)
                .content("{\"jogoId\":%d,%s,\"ordemExibicao\":90}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated())
                .andExpect(header().string(CABECALHO, "1"));
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long criarFicha() throws Exception {
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }
}
