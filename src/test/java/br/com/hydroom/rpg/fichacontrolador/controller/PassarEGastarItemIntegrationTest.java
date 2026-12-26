package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Passar item entre fichas e gastar")
class PassarEGastarItemIntegrationTest extends ContratoMvcTestBase {

    private Long minha;
    private Long outra;
    private Long npc;
    private Long item;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        minha = personagem(jogador.getId(), "Ana");
        outra = personagem(mestre.getId(), "Bruno");
        npc = criarEObterId("/api/v1/jogos/{j}/npcs", "{\"nome\":\"Vulto Secreto\"}", jogo.getId());
        Long raridade = ((Number) entityManager.createQuery(
                        "SELECT r.id FROM RaridadeItemConfig r WHERE r.jogo.id = :j ORDER BY r.ordemExibicao")
                .setParameter("j", jogo.getId()).setMaxResults(1).getSingleResult()).longValue();
        item = criarEObterId("/api/v1/fichas/{f}/itens/customizado",
                "{\"nome\":\"Flecha\",\"raridadeId\":%d,\"peso\":1,\"quantidade\":10}".formatted(raridade), minha);
    }

    private Long personagem(Long dono, String nome) throws Exception {
        Long id = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"%s\",\"jogadorId\":%d}".formatted(jogo.getId(), nome, dono), jogo.getId());
        entityManager.find(Ficha.class, id).setStatus(FichaStatus.ATIVA);
        sincronizar();
        return id;
    }

    private ResultActions passar(br.com.hydroom.rpg.fichacontrolador.model.Usuario quem, Long de, Long para,
                                 int quantidade) throws Exception {
        return como(quem, post("/api/v1/fichas/{f}/itens/{i}/transferir", de, item)
                .content("{\"fichaDestinoId\":%d,\"quantidade\":%d}".formatted(para, quantidade)));
    }

    private ResultActions mochila(Long ficha) throws Exception {
        return como(mestre, get("/api/v1/fichas/{f}/itens", ficha));
    }

    private ResultActions gastar(int quantidade) throws Exception {
        return como(jogador, post("/api/v1/fichas/{f}/itens/{i}/gastar", minha, item)
                .content("{\"quantidade\":%d}".formatted(quantidade)));
    }

    @Test
    @DisplayName("Jogador passa parte a outro personagem, com registro nos dois lados")
    void passaParte() throws Exception {
        passar(jogador, minha, outra, 3).andExpect(status().isNoContent());

        mochila(minha).andExpect(jsonPath("$.inventario[0].quantidade").value(7));
        mochila(outra).andExpect(jsonPath("$.inventario[0].quantidade").value(3))
                .andExpect(jsonPath("$.inventario[0].nome").value("Flecha"));
        como(jogador, get("/api/v1/fichas/{f}/itens/movimentos", minha))
                .andExpect(jsonPath("$[0].tipo").value("PASSOU"))
                .andExpect(jsonPath("$[0].outraFichaNome").value("Bruno"));
        como(mestre, get("/api/v1/fichas/{f}/itens/movimentos", outra))
                .andExpect(jsonPath("$[0].tipo").value("RECEBEU"));
        passar(jogador, minha, outra, 8).andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Jogador não passa para NPC nem o vê; o Mestre passa, e o registro não revela o NPC")
    void npc() throws Exception {
        como(jogador, get("/api/v1/fichas/{f}/itens/destinos", minha))
                .andExpect(jsonPath("$.destinos", hasSize(1)))
                .andExpect(jsonPath("$.destinos[0].nome").value("Bruno"));
        passar(jogador, minha, npc, 1).andExpect(status().isNotFound());

        passar(mestre, minha, npc, 10).andExpect(status().isNoContent());

        mochila(npc).andExpect(jsonPath("$.inventario[0].quantidade").value(10));
        mochila(minha).andExpect(jsonPath("$.inventario", hasSize(0)));
        como(jogador, get("/api/v1/fichas/{f}/itens/movimentos", minha))
                .andExpect(jsonPath("$[0].outraFichaNome").doesNotExist());
    }

    @Test
    @DisplayName("Regra desligada: só o Mestre passa")
    void regraDesligada() throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"jogadoresPassamItens\":false}"))
                .andExpect(jsonPath("$.jogadoresPassamItens").value(false));

        como(jogador, get("/api/v1/fichas/{f}/itens/destinos", minha))
                .andExpect(jsonPath("$.podePassar").value(false));
        passar(jogador, minha, outra, 1).andExpect(status().isForbidden());
        passar(mestre, minha, outra, 1).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Ficha morta não recebe nem gasta, e outro jogo é recusado")
    void recusas() throws Exception {
        var outroJogo = criarJogo(mestre, "Outro " + minha);
        Long longe = criarEObterId("/api/v1/jogos/{j}/npcs", "{\"nome\":\"Longe\"}", outroJogo.getId());
        passar(mestre, minha, longe, 1).andExpect(status().is4xxClientError());

        entityManager.find(Ficha.class, outra).setStatus(FichaStatus.MORTA);
        sincronizar();
        passar(mestre, minha, outra, 1).andExpect(status().is4xxClientError());

        entityManager.find(Ficha.class, minha).setStatus(FichaStatus.MORTA);
        sincronizar();
        gastar(1).andExpect(status().is4xxClientError());
        mochila(minha).andExpect(jsonPath("$.inventario[0].quantidade").value(10));
    }

    @Test
    @DisplayName("O mesmo toque repetido gasta uma vez só")
    void chaveRepetida() throws Exception {
        for (int i = 0; i < 2; i++) {
            como(jogador, post("/api/v1/fichas/{f}/itens/{i}/gastar", minha, item)
                    .content("{\"quantidade\":3,\"chave\":\"toque-0001\"}"))
                    .andExpect(jsonPath("$.restante").value(7));
        }
    }

    @Test
    @DisplayName("Gastar até zerar tira da mochila, e o desfazer traz de volta uma vez só")
    void gastaEDesfaz() throws Exception {
        gastar(1).andExpect(jsonPath("$.restante").value(9));
        Long movimento = ((Number) ler(gastar(9).andExpect(jsonPath("$.restante").value(0)), "$.movimentoId"))
                .longValue();
        mochila(minha).andExpect(jsonPath("$.inventario", hasSize(0)));

        como(jogador, post("/api/v1/fichas/{f}/itens/gastos/{m}/desfazer", minha, movimento))
                .andExpect(jsonPath("$.restante").value(9));
        mochila(minha).andExpect(jsonPath("$.inventario[0].quantidade").value(9));
        como(jogador, post("/api/v1/fichas/{f}/itens/gastos/{m}/desfazer", minha, movimento))
                .andExpect(status().is4xxClientError());
    }
}
