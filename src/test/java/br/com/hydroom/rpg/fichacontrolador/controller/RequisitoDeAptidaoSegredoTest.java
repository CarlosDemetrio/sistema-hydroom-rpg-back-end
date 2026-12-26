package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-64 - Insólitus exigido por aptidão continua secreto")
class RequisitoDeAptidaoSegredoTest extends ContratoMvcTestBase {

    private static final String SEGREDO = "Pacto Oculto";
    private static final String APTIDOES = "/api/v1/configuracoes/aptidoes";

    @Autowired private VantagemConfigRepository vantagens;

    private VantagemConfig secreta;
    private Long tipo;
    private Long aptidao;
    private Long ficha;

    @BeforeEach
    void plantar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        secreta = vantagens.save(VantagemConfig.builder().jogo(jogo).nome(SEGREDO).formulaCusto("0").nivelMaximo(1)
                .tipoVantagem(TipoVantagem.INSOLITUS).ordemExibicao(999).build());
        tipo = entityManager.createQuery("select t.id from TipoAptidao t where t.jogo.id = :jogo order by t.id", Long.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
        aptidao = ((Number) ler(como(mestre, post(APTIDOES).content(
                "{\"jogoId\":%d,\"tipoAptidaoId\":%d,\"nome\":\"Ritual X\",\"requisitos\":[{\"grupo\":0,\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}]}"
                        .formatted(jogo.getId(), tipo, secreta.getId()))).andExpect(status().isCreated()), "$.id")).longValue();
        ficha = ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    private String corpo(ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private List<String> leituras(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario) throws Exception {
        List<String> corpos = new ArrayList<>();
        corpos.add(corpo(como(usuario, get("/api/v1/jogos/{j}/pacote-regras", jogo.getId())).andExpect(status().isOk())));
        for (String consulta : List.of("", "&nome=Ritual", "&tipoAptidaoId=" + tipo)) {
            corpos.add(corpo(como(usuario, get(APTIDOES + "?jogoId=" + jogo.getId() + consulta))
                    .andExpect(status().isOk())));
        }
        corpos.add(corpo(como(usuario, get(APTIDOES + "/{id}", aptidao)).andExpect(status().isOk())));
        corpos.add(corpo(como(usuario, get("/api/v1/fichas/{f}/aptidoes", ficha)).andExpect(status().isOk())));
        corpos.add(corpo(como(usuario, put("/api/v1/fichas/{f}/aptidoes", ficha)
                .content("[{\"aptidaoConfigId\":%d,\"base\":0}]".formatted(aptidao))).andExpect(status().isOk())));
        assertThat(corpos).allMatch(c -> c.contains("requisitos"));
        return corpos;
    }

    private void ve(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario) throws Exception {
        assertThat(leituras(usuario)).allMatch(c -> c.contains(SEGREDO));
    }

    @Test
    @DisplayName("Sem o Insólitus, nem nome nem id em leitura alguma nem na recusa")
    void jogadorNaoVe() throws Exception {
        String id = "(?s).*\"requisitoId\":" + secreta.getId() + "\\b.*";
        assertThat(leituras(jogador)).noneMatch(c -> c.contains(SEGREDO) || c.matches(id));
        como(jogador, get(APTIDOES + "/{id}", aptidao))
                .andExpect(jsonPath("$.requisitos[0].secreto").value(true))
                .andExpect(jsonPath("$.requisitos[0].nivelMinimo").isEmpty());

        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha)
                .content("[{\"aptidaoConfigId\":%d,\"base\":1}]".formatted(aptidao)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ritual X requer um requisito que só o Mestre conhece."));
    }

    @Test
    @DisplayName("A exportação, que leva o nome, não é do jogador")
    void exportacaoSoDoMestre() throws Exception {
        como(jogador, get("/api/v1/jogos/{j}/config/export", jogo.getId())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Mestre vê")
    void mestreVe() throws Exception {
        ve(mestre);
    }

    @Test
    @DisplayName("Jogador que já recebeu o Insólitus vê")
    void concedido() throws Exception {
        como(mestre, post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", ficha, secreta.getId()))
                .andExpect(status().isCreated());
        ve(jogador);
    }
}
