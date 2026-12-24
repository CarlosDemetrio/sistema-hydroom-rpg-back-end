package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 - Requisito excluído e NPC do jogador")
class RequisitoExcluidoENpcIntegrationTest extends ContratoMvcTestBase {

    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;

    @Test
    @DisplayName("Vantagem com requisito excluído não derruba a lista e não pode ser comprada")
    void requisitoExcluidoContaComoNaoAtendido() throws Exception {
        VantagemConfig requisito = vantagem("Requisito Sumido");
        VantagemConfig alvo = vantagem("Dependente");
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(alvo).tipo(TipoPreRequisito.VANTAGEM).requisito(requisito).nivelMinimo(1).build());
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long ficha = criarEObterIdComo("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId()));
        Raca raca = Raca.builder().jogo(jogo).nome("Raca Sumida").ordemExibicao(90).build();
        entityManager.persist(raca);
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(vantagem("Da Raca Sumida")).tipo(TipoPreRequisito.RACA).raca(raca).build());
        sincronizar();
        entityManager.find(VantagemConfig.class, requisito.getId()).delete();
        entityManager.find(Raca.class, raca.getId()).delete();

        String item = "$[?(@.vantagemConfigId == %d)]".formatted(alvo.getId());
        como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(status().isOk())
                .andExpect(jsonPath(item + ".podeComprar").value(false))
                .andExpect(jsonPath(item + ".motivos[0]").value(hasItem(containsString("requisito excluído pelo Mestre"))));
        como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(alvo.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("requisito excluído pelo Mestre")));
    }

    private Long criarEObterIdComo(String json) throws Exception {
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(json))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private VantagemConfig vantagem(String nome) {
        return vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).formulaCusto("0").nivelMaximo(3)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
    }
}
