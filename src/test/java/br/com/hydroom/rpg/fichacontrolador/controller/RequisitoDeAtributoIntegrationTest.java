package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-55 - Requisito de atributo conta os pontos de nível")
class RequisitoDeAtributoIntegrationTest extends ContratoMvcTestBase {

    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;

    @Test
    @DisplayName("Base 10 + nível 2 atende 12; 'outros' não entra na conta")
    void requisitoSomaBaseENivel() throws Exception {
        var resposta = como(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        Long ficha = ((Number) ler(resposta, "$.id")).longValue();
        sincronizar();
        FichaAtributo atributo = entityManager
                .createQuery("select a from FichaAtributo a where a.ficha.id = :ficha", FichaAtributo.class)
                .setParameter("ficha", ficha).setMaxResults(1).getSingleResult();
        atributo.setBase(10);
        atributo.setNivel(2);
        atributo.setOutros(5);
        AtributoConfig config = atributo.getAtributoConfig();
        VantagemConfig alcanca = vantagemQueExige("Exige Doze", config, 12);
        VantagemConfig naoAlcanca = vantagemQueExige("Exige Treze", config, 13);

        como(mestre, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(status().isOk())
                .andExpect(jsonPath(podeComprar(alcanca)).value(contains(true)))
                .andExpect(jsonPath(podeComprar(naoAlcanca)).value(contains(false)));
        como(mestre, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(naoAlcanca.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("13 (você tem 12)")));
        como(mestre, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(alcanca.getId())))
                .andExpect(status().isCreated());
    }

    private String podeComprar(VantagemConfig vantagem) {
        return "$[?(@.vantagemConfigId == %d)].podeComprar".formatted(vantagem.getId());
    }

    private VantagemConfig vantagemQueExige(String nome, AtributoConfig atributo, int minimo) {
        VantagemConfig vantagem = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).formulaCusto("0").nivelMaximo(3)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(vantagem).tipo(TipoPreRequisito.ATRIBUTO).atributo(atributo).valorMinimo(minimo).build());
        return vantagem;
    }
}
