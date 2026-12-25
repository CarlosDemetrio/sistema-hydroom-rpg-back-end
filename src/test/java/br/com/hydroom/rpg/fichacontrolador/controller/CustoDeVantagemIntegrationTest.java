package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-56 - Custo de vantagem: total ou por nível")
class CustoDeVantagemIntegrationTest extends ContratoMvcTestBase {

    private static final String REGRAS = "/api/v1/jogos/{j}/regras";

    @Autowired private VantagemConfigRepository vantagemRepository;

    @BeforeEach
    void darPontos() {
        entityManager.createQuery("update PontosVantagemConfig p set p.pontosGanhos = 100 "
                + "where p.jogo.id = :jogo and p.nivel = 1").setParameter("jogo", jogo.getId()).executeUpdate();
        sincronizar();
    }

    @Test
    @DisplayName("Regras: padrão TOTAL, só muda o que veio, e o pacote leva o modo")
    void regrasEPacote() throws Exception {
        pacote().andExpect(jsonPath("$.modoCustoVantagem").value("TOTAL"));
        como(mestre, get(REGRAS, jogo.getId())).andExpect(jsonPath("$.modoCustoVantagem").value("TOTAL"));

        modo("POR_NIVEL");
        como(mestre, put(REGRAS, jogo.getId()).content("{\"danoMembroAfetaVidaTotal\":false}"))
                .andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));

        pacote().andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));
        como(mestre, put(REGRAS, jogo.getId()).content("{\"modoCustoVantagem\":\"METADE\"}"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions pacote() throws Exception {
        return como(mestre, get("/api/v1/jogos/{j}/pacote-regras", jogo.getId())).andExpect(status().isOk());
    }

    private void modo(String modo) throws Exception {
        como(mestre, put(REGRAS, jogo.getId()).content("{\"modoCustoVantagem\":\"%s\"}".formatted(modo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modoCustoVantagem").value(modo));
    }

    private VantagemConfig vantagem(String nome, String formula) {
        return vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).formulaCusto(formula).nivelMaximo(5)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
    }

    private Long ficha() throws Exception {
        return fichaDe(mestre);
    }

    private Long fichaDoJogador() throws Exception {
        return fichaDe(jogador);
    }

    private Long fichaDe(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario) throws Exception {
        var resposta = como(usuario, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long comprar(Long ficha, VantagemConfig vantagem) throws Exception {
        return comprar(mestre, ficha, vantagem);
    }

    private Long comprar(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario, Long ficha,
                         VantagemConfig vantagem) throws Exception {
        var resposta = como(usuario, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(vantagem.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private ResultActions subir(Long ficha, Long linha) throws Exception {
        return como(mestre, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, linha)).andExpect(status().isOk());
    }

    private ResultActions listar(Long ficha) throws Exception {
        return como(mestre, get("/api/v1/fichas/{f}/vantagens", ficha)).andExpect(status().isOk());
    }

    private void disponivel(Long ficha, VantagemConfig vantagem, org.hamcrest.Matcher<?> custo) throws Exception {
        como(mestre, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha)).andExpect(jsonPath(
                "$[?(@.vantagemConfigId == %d)].custoProximoNivel".formatted(vantagem.getId())).value(custo));
    }

    private String motivos(VantagemConfig vantagem) {
        return "$[?(@.vantagemConfigId == %d)].motivos".formatted(vantagem.getId());
    }
}
