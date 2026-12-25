package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** BE-28: XP e renascimentos são do Mestre, e a configuração de vantagens é só de quem está no jogo. */
@DisplayName("Jogador não muda o próprio XP, e vantagens só para quem participa")
class XpEVantagemAcessoIntegrationTest extends ContratoMvcTestBase {

    private static final String SO_MESTRE = "Somente o Mestre pode mudar o XP e os renascimentos da ficha.";
    private static final String VANTAGENS = "/api/v1/configuracoes/vantagens";

    private JogoParticipante participacao;
    private Long fichaId;
    private Long vantagemId;

    @BeforeEach
    void montar() throws Exception {
        participacao = participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        fichaId = ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated()), "$.id")).longValue();
        vantagemId = ((Number) ler(como(mestre, get(VANTAGENS).param("jogoId", jogo.getId().toString())),
                "$[0].id")).longValue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"nome\":\"X\",\"xp\":5000}", "{\"nome\":\"X\",\"renascimentos\":2}"})
    @DisplayName("Jogador que muda XP ou renascimentos leva 403 e nada é gravado")
    void jogadorNaoMuda(String corpo) throws Exception {
        como(jogador, put("/api/v1/fichas/{id}", fichaId).content(corpo))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").value(SO_MESTRE));

        como(mestre, get("/api/v1/fichas/{id}", fichaId))
                .andExpect(jsonPath("$.nome").value("Herói"))
                .andExpect(jsonPath("$.xp").value(0))
                .andExpect(jsonPath("$.renascimentos").value(0));
    }

    @Test
    @DisplayName("Jogador que manda a ficha inteira com os valores atuais salva o resto")
    void valorIgualPassa() throws Exception {
        como(jogador, put("/api/v1/fichas/{id}", fichaId)
                .content("{\"nome\":\"Novo\",\"xp\":0,\"renascimentos\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Novo"));
    }

    @Test
    @DisplayName("Mestre muda os dois; o administrador dono da ficha também")
    void mestreEAdminMudam() throws Exception {
        como(mestre, put("/api/v1/fichas/{id}", fichaId).content("{\"xp\":100,\"renascimentos\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.xp").value(100));

        jogador.setRole("ADMIN");
        usuarioRepository.save(jogador);
        como(jogador, put("/api/v1/fichas/{id}", fichaId).content("{\"xp\":200}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.xp").value(200));
    }

    @Test
    @DisplayName("Quem participa lê vantagens e efeitos; o Insólitus que não tem, só o Mestre")
    void participanteLe() throws Exception {
        como(mestre, post(VANTAGENS).content(("{\"jogoId\":%d,\"nome\":\"Dom Antigo\",\"nivelMaximo\":1,"
                + "\"formulaCusto\":\"0\",\"tipoVantagem\":\"INSOLITUS\"}").formatted(jogo.getId())))
                .andExpect(status().isCreated());

        como(jogador, get(VANTAGENS).param("jogoId", jogo.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.nome == 'Dom Antigo')]").isEmpty());
        como(mestre, get(VANTAGENS).param("jogoId", jogo.getId().toString()))
                .andExpect(jsonPath("$[?(@.nome == 'Dom Antigo')]").isNotEmpty());

        for (Usuario quem : new Usuario[]{jogador, mestre}) {
            como(quem, get(VANTAGENS).param("jogoId", jogo.getId().toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").exists());
            como(quem, get(VANTAGENS + "/{id}", vantagemId)).andExpect(status().isOk());
            como(quem, get(VANTAGENS + "/{id}/prerequisitos", vantagemId)).andExpect(status().isOk());
            efeitos(quem, jogo.getId(), 200);
        }
    }

    @Test
    @DisplayName("Banido e quem nunca entrou levam 403, mesmo passando o id de um jogo seu")
    void foraDoJogoNaoLe() throws Exception {
        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        Long outroJogo = criarJogo(estranho, "Jogo do estranho").getId();
        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/banir", jogo.getId(), participacao.getId()))
                .andExpect(status().isOk());

        for (Usuario quem : new Usuario[]{jogador, estranho}) {
            como(quem, get(VANTAGENS).param("jogoId", jogo.getId().toString())).andExpect(status().isForbidden());
            como(quem, get(VANTAGENS + "/{id}", vantagemId)).andExpect(status().isForbidden());
            como(quem, get(VANTAGENS + "/{id}/prerequisitos", vantagemId)).andExpect(status().isForbidden());
            efeitos(quem, jogo.getId(), 403);
        }
        efeitos(estranho, outroJogo, 403);
    }

    @Test
    @DisplayName("Vantagem excluída não entrega os pré-requisitos a ninguém")
    void excluidaNaoEntregaPreRequisitos() throws Exception {
        Long nova = ((Number) ler(como(mestre, post(VANTAGENS).content(
                ("{\"jogoId\":%d,\"nome\":\"Segredo\",\"nivelMaximo\":1,\"formulaCusto\":\"0\"}")
                        .formatted(jogo.getId()))).andExpect(status().isCreated()), "$.id")).longValue();
        como(mestre, post(VANTAGENS + "/{id}/prerequisitos", nova)
                .content("{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(vantagemId)))
                .andExpect(status().isCreated());
        como(mestre, delete(VANTAGENS + "/{id}", nova)).andExpect(status().isNoContent());
        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/banir", jogo.getId(), participacao.getId()))
                .andExpect(status().isOk());

        como(jogador, get(VANTAGENS + "/{id}/prerequisitos", nova)).andExpect(status().isNotFound());
        como(mestre, get(VANTAGENS + "/{id}/prerequisitos", nova)).andExpect(status().isNotFound());
    }

    private void efeitos(Usuario quem, Long jogoId, int esperado) throws Exception {
        como(quem, get("/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos", jogoId, vantagemId))
                .andExpect(status().is(esperado));
    }
}
