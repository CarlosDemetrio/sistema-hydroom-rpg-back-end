package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-112: Influência")
class InfluenciaIntegrationTest extends ContratoMvcTestBase {

    private static final String BASE = "/api/v1/jogos/{j}/influencia";
    private static final List<String> GANHOS = List.of("Participação ativa", "Respeito ao turno e à cena",
            "Engajamento fora da sessão", "Participar dos encontros do grupo", "Pontualidade (até 15 minutos)");
    private static final List<String> PERDAS = List.of("Atraso sem aviso", "Climinha, indireta ou birra",
            "Mentir para o grupo");

    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private Eventos eventos;

    private Long heroi;
    private Long outroHeroi;
    private Usuario outroJogador;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        outroJogador = criarUsuario("Outro Jogador", "JOGADOR");
        participar(jogo, outroJogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        heroi = ficha(jogador, "Herói");
        outroHeroi = ficha(outroJogador, "Outro");
    }

    private Long ficha(Usuario dono, String nome) throws Exception {
        Long id = ((Number) ler(como(dono, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\"}".formatted(jogo.getId(), nome)))
                .andExpect(status().isCreated()), "$.id")).longValue();
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", id);
        return id;
    }

    private static String lista(List<String> nomes) {
        return nomes.stream().map(n -> "\"" + n + "\"").collect(Collectors.joining(",", "[", "]"));
    }

    private static String sessao(int diasAtras, Long fichaId, List<String> acoes) {
        return "{\"data\":\"%s\",\"personagens\":[{\"fichaId\":%d,\"acoes\":%s}]}"
                .formatted(LocalDate.now().minusDays(diasAtras), fichaId, lista(acoes));
    }

    private ResultActions fechar(int diasAtras, Long fichaId, List<String> acoes) throws Exception {
        return como(mestre, post(BASE + "/sessoes", jogo.getId()).content(sessao(diasAtras, fichaId, acoes)));
    }

    private ResultActions painel() throws Exception {
        return como(mestre, get(BASE, jogo.getId())).andExpect(status().isOk());
    }

    private String doHeroi(String campo) {
        return "$.personagens[?(@.fichaId==" + heroi + ")]." + campo;
    }

    @Test
    @DisplayName("Ganho e perda têm limite, o nível anda de 3 em 3 e a sobra fica guardada")
    void contaDaSessao() throws Exception {
        fechar(3, heroi, GANHOS).andExpect(status().isOk())
                .andExpect(jsonPath("$.lancamentos[0].pontos").value(4))
                .andExpect(jsonPath(doHeroi("nivel")).value(6))
                .andExpect(jsonPath(doHeroi("sobra")).value(1));
        // +1 de sobra e -3 (a perda de -4 é limitada): fica -2, ainda sem descer
        fechar(2, heroi, PERDAS).andExpect(jsonPath(doHeroi("nivel")).value(6))
                .andExpect(jsonPath(doHeroi("sobra")).value(-2));
        fechar(1, heroi, List.of("Atraso sem aviso")).andExpect(jsonPath(doHeroi("nivel")).value(5))
                .andExpect(jsonPath(doHeroi("sobra")).value(0));
    }

    @Test
    @DisplayName("Mesma data corrige; corrigir e desfazer refazem o nível sem apagar nada")
    void corrigirEDesfazer() throws Exception {
        fechar(1, heroi, GANHOS);
        fechar(1, heroi, GANHOS).andExpect(jsonPath("$.lancamentos.length()").value(1))
                .andExpect(jsonPath(doHeroi("nivel")).value(6));
        Number id = ler(painel(), "$.lancamentos[0].id");

        como(mestre, put(BASE + "/lancamentos/{id}", jogo.getId(), id).content("{\"acoes\":[]}"))
                .andExpect(jsonPath(doHeroi("nivel")).value(5));
        como(mestre, put(BASE + "/lancamentos/{id}", jogo.getId(), id)
                .content("{\"acoes\":" + lista(GANHOS) + "}"));
        como(mestre, delete(BASE + "/lancamentos/{id}", jogo.getId(), id))
                .andExpect(jsonPath(doHeroi("nivel")).value(5))
                .andExpect(jsonPath("$.lancamentos[0].desfeito").value(true));
    }

    @Test
    @DisplayName("Grupo é a média, para baixo, de quem participou da última sessão")
    void grupo() throws Exception {
        fechar(1, heroi, GANHOS);
        como(mestre, post(BASE + "/sessoes", jogo.getId()).content(
                ("{\"data\":\"%s\",\"personagens\":[{\"fichaId\":%d,\"acoes\":[]},"
                        + "{\"fichaId\":%d,\"acoes\":[]}]}").formatted(LocalDate.now(), heroi, outroHeroi)))
                .andExpect(jsonPath("$.grupo.participantes").value(2))
                .andExpect(jsonPath("$.grupo.nivel").value(5))
                .andExpect(jsonPath("$.grupo.xp").value("Sugestão: +5% de XP ao fim da sessão."));
    }

    @Test
    @DisplayName("De fábrica o jogador não vê nada, nem por evento em tempo real")
    void jogadorNaoVePorPadrao() throws Exception {
        clearInvocations(eventos);
        fechar(1, heroi, GANHOS).andExpect(status().isOk());
        Number id = ler(painel(), "$.lancamentos[0].id");
        como(mestre, put(BASE + "/lancamentos/{id}", jogo.getId(), id).content("{\"acoes\":[]}"));
        como(mestre, delete(BASE + "/lancamentos/{id}", jogo.getId(), id)).andExpect(status().isOk());

        como(jogador, get(BASE + "/minha", jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        como(jogador, get(BASE, jogo.getId())).andExpect(status().isForbidden());
        verifyNoInteractions(eventos);
    }

    @Test
    @DisplayName("Ligada a regra, o jogador vê só o próprio nível, sem ações; não escreve nem vê o painel")
    void visaoDoJogador() throws Exception {
        fechar(1, heroi, GANHOS);
        como(mestre, put(BASE + "/config", jogo.getId()).content("{\"jogadorVe\":true}"))
                .andExpect(jsonPath("$.config.jogadorVe").value(true));

        como(jogador, get(BASE + "/minha", jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fichaId").value(heroi.intValue()))
                .andExpect(jsonPath("$[0].nivel").value(6))
                .andExpect(jsonPath("$[0].sobra").doesNotExist())
                .andExpect(jsonPath("$[0].acoes").doesNotExist());
        como(jogador, get(BASE, jogo.getId())).andExpect(status().isForbidden());
        recusaEscrita(jogador);
    }

    @Test
    @DisplayName("Mestre de outro jogo leva 403 em tudo")
    void mestreDeOutroJogo() throws Exception {
        Usuario intruso = criarUsuario("Outro Mestre", "MESTRE");
        criarJogo(intruso, "Outra mesa");

        como(intruso, get(BASE, jogo.getId())).andExpect(status().isForbidden());
        como(intruso, get(BASE + "/minha", jogo.getId())).andExpect(status().isForbidden());
        recusaEscrita(intruso);
    }

    private void recusaEscrita(Usuario quem) throws Exception {
        como(quem, post(BASE + "/sessoes", jogo.getId()).content(sessao(1, heroi, List.of())))
                .andExpect(status().isForbidden());
        como(quem, put(BASE + "/config", jogo.getId()).content("{}")).andExpect(status().isForbidden());
        como(quem, put(BASE + "/lancamentos/1", jogo.getId()).content("{}")).andExpect(status().isForbidden());
        como(quem, delete(BASE + "/lancamentos/1", jogo.getId())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Jogo sem escolha gravada nasce desligado; o Mestre liga e a ficha não muda")
    void jogoExistenteDesligado() throws Exception {
        sincronizar();
        jdbc.update("UPDATE regras_jogo SET influencia_ligada = NULL WHERE jogo_id = ?", jogo.getId());

        como(mestre, get(BASE, jogo.getId())).andExpect(status().is4xxClientError());
        como(jogador, get("/api/v1/jogos/{j}/regras", jogo.getId()))
                .andExpect(jsonPath("$.partes.INFLUENCIA").value(false));

        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"INFLUENCIA\":true}}"))
                .andExpect(jsonPath("$.partes.INFLUENCIA").value(true));
        painel();
    }

    @Test
    @DisplayName("Regras: muda só o que veio; trocar depois não refaz o que já foi contado")
    void regras() throws Exception {
        painel().andExpect(jsonPath("$.config.acoes.length()").value(13))
                .andExpect(jsonPath("$.config.maximoGanho").value(4));
        fechar(1, heroi, GANHOS);

        como(mestre, put(BASE + "/config", jogo.getId()).content("{\"pontosPorNivel\":2,\"nivelInicial\":7}"))
                .andExpect(jsonPath("$.config.maximoGanho").value(4))
                .andExpect(jsonPath(doHeroi("nivel")).value(6));

        como(mestre, put(BASE + "/config", jogo.getId())
                .content("{\"acoes\":[{\"nome\":\"A\",\"pontos\":0}]}"))
                .andExpect(status().is4xxClientError());
    }
}
