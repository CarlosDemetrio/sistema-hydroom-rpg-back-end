package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Itens do catálogo padrão pela API")
class ItensDoPadraoContratoIntegrationTest extends ContratoMvcTestBase {

    private static final String ROTA = "/api/v1/configuracoes/itens/padrao";
    private static final String TOCHA = "{\"nomes\":[\"Tocha\"]}";

    @Test
    @DisplayName("Jogador do jogo e Mestre de outro jogo recebem 403 nas duas rotas")
    void soOMestreDoJogo() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        var estranho = criarUsuario("Estranho", "MESTRE");
        criarJogo(estranho, "Outro " + UUID.randomUUID());

        for (var quem : java.util.List.of(jogador, estranho)) {
            como(quem, get(ROTA).param("jogoId", jogo.getId().toString())).andExpect(status().isForbidden());
            como(quem, post(ROTA).param("jogoId", jogo.getId().toString()).content(TOCHA))
                    .andExpect(status().isForbidden());
            como(quem, get(ROTA + "/atualizacao").param("jogoId", jogo.getId().toString()))
                    .andExpect(status().isForbidden());
            como(quem, post(ROTA + "/atualizacao").param("jogoId", jogo.getId().toString()).content(TOCHA))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("O Mestre vê a prévia e acrescenta; lista vazia ou grande demais é recusada")
    void mestre() throws Exception {
        String id = jogo.getId().toString();

        como(mestre, get(ROTA).param("jogoId", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(302)))
                .andExpect(jsonPath("$[0].situacao").value("JA_EXISTE"));
        como(mestre, post(ROTA).param("jogoId", id).content(TOCHA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ignorados").value(1))
                .andExpect(jsonPath("$.criados").value(0));
        String demais = "\"Tocha\",".repeat(200) + "\"Tocha\"";
        for (String nomes : java.util.List.of("", demais)) {
            como(mestre, post(ROTA).param("jogoId", id).content("{\"nomes\":[" + nomes + "]}"))
                    .andExpect(status().isBadRequest());
        }
        como(mestre, post(ROTA).param("jogoId", id).content("{\"nomes\":[\"Sabre de Luz\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Jogo novo não tem o que atualizar; nome fora do catálogo é recusado")
    void atualizacao() throws Exception {
        String id = jogo.getId().toString();

        como(mestre, get(ROTA + "/atualizacao").param("jogoId", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(0)))
                .andExpect(jsonPath("$.novos").value(0));
        como(mestre, post(ROTA + "/atualizacao").param("jogoId", id).content(TOCHA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.atualizados").value(0))
                .andExpect(jsonPath("$.ignorados").value(1));
        como(mestre, post(ROTA + "/atualizacao").param("jogoId", id).content("{\"nomes\":[\"Sabre de Luz\"]}"))
                .andExpect(status().isBadRequest());
    }
}
