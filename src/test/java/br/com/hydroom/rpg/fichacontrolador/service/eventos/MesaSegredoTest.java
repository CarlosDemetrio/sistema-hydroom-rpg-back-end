package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.DadoDoConflito;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** O que o jogador não pode saber: a jogada escondida não deixa rastro nenhum para ele. */
@DisplayName("Mesa online: o segredo, com duas contas")
class MesaSegredoTest extends LigacaoTestBase {

    private static final String MESA = "/api/v1/jogos/{j}/mesa";
    private static final String SO_MESTRE = "mesa [mestre]";
    private static final String TODOS = "mesa [dono, mestre, outro]";

    @MockitoBean private DadoDoConflito dado;

    @BeforeEach
    void abrirMesa() throws Exception {
        when(dado.applyAsInt(anyInt())).thenReturn(3);
        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"MESA_ONLINE\":true}}"));
        pedir(mestre, post(MESA + "/abrir", jogo.getId()));
    }

    private static String livre(String visibilidade, String mais) {
        return "{\"chave\":\"" + UUID.randomUUID() + "\",\"tipo\":\"LIVRE\","
                + "\"livre\":{\"grupos\":[{\"faces\":20,\"quantos\":1}],\"soma\":2}"
                + (visibilidade == null ? "" : ",\"visibilidade\":\"" + visibilidade + "\"") + mais + "}";
    }

    private String jogar(Usuario quem, String corpo) throws Exception {
        return pedir(quem, post(MESA + "/jogadas", jogo.getId()).content(corpo));
    }

    private String idDaJogada(String visibilidade, String mais) throws Exception {
        return JsonPath.read(jogar(mestre, livre(visibilidade, mais)), "$.id");
    }

    private Map<String, String> tudoQueLe(Usuario quem) throws Exception {
        Map<String, String> lido = new LinkedHashMap<>();
        lido.put("mesa", pedir(quem, get(MESA, jogo.getId())));
        lido.put("jogadas", pedir(quem, get(MESA + "/jogadas", jogo.getId())));
        lido.put("anteriores", pedir(quem, get(MESA + "/anteriores", jogo.getId())));
        lido.put("regras", pedir(quem, get("/api/v1/jogos/{j}/regras", jogo.getId())));
        return lido;
    }

    /** Status e corpo, sem a hora do erro. */
    private String resposta(Usuario quem, AbstractMockHttpServletRequestBuilder<?> pedido) throws Exception {
        var resposta = responder(quem, pedido);
        return resposta.getStatus() + " " + resposta.getContentAsString(StandardCharsets.UTF_8)
                .replaceAll("\"timestamp\":\"?[^\",}]*\"?", "\"timestamp\":0");
    }

    private Long npc(String nome) throws Exception {
        Long ficha = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\"}".formatted(jogo.getId(), nome)));
        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);
        return ficha;
    }

    @Test
    @DisplayName("antes e depois da jogada escondida o jogador lê letra por letra o mesmo")
    void escondidaNaoDeixaRastro() throws Exception {
        Map<String, String> antes = tudoQueLe(dono);

        String feita = jogar(mestre, livre("ESCONDIDA", ""));
        assertThat(enviados()).containsExactly(SO_MESTRE);
        assertThat(tudoQueLe(dono)).isEqualTo(antes);

        assertThat(JsonPath.<String>read(feita, "$.visibilidade")).isEqualTo("ESCONDIDA");
        String doMestre = pedir(mestre, get(MESA + "/jogadas", jogo.getId()));
        assertThat(JsonPath.<List<String>>read(doMestre, "$.jogadas[*].id"))
                .containsExactly(JsonPath.<String>read(feita, "$.id"));
    }

    @Test
    @DisplayName("35 escondidas não mudam nem o temMais do jogador")
    void muitasEscondidas() throws Exception {
        jogar(mestre, livre("ABERTA", ""));
        Map<String, String> antes = tudoQueLe(dono);

        for (int i = 0; i < 35; i++) {
            jogar(mestre, livre("ESCONDIDA", ""));
        }

        assertThat(tudoQueLe(dono)).isEqualTo(antes);
        String doMestre = pedir(mestre, get(MESA + "/jogadas", jogo.getId()));
        assertThat(JsonPath.<List<String>>read(doMestre, "$.jogadas[*].id")).hasSize(30);
        assertThat(JsonPath.<Boolean>read(doMestre, "$.temMais")).isTrue();

        List<String> ids = JsonPath.read(doMestre, "$.jogadas[*].id");
        String resto = pedir(mestre, get(MESA + "/jogadas?antesDe={id}", jogo.getId(), ids.getLast()));
        assertThat(JsonPath.<List<String>>read(resto, "$.jogadas[*].id")).hasSize(6).doesNotContainAnyElementsOf(ids);
        assertThat(JsonPath.<Boolean>read(resto, "$.temMais")).isFalse();
    }

    @Test
    @DisplayName("sem escolher, a jogada do Mestre é escondida")
    void mestreSemEscolher() throws Exception {
        String feita = jogar(mestre, livre(null, ""));

        assertThat(enviados()).containsExactly(SO_MESTRE);
        assertThat(JsonPath.<String>read(feita, "$.visibilidade")).isEqualTo("ESCONDIDA");
    }

    @Test
    @DisplayName("pedir a escondida pelo id responde igual a um id que não existe")
    void idEscondidoIgualAInexistente() throws Exception {
        String escondida = idDaJogada("ESCONDIDA", "");
        String inexistente = UUID.randomUUID().toString();

        String daEscondida = resposta(dono, get(MESA + "/jogadas?antesDe={id}", jogo.getId(), escondida));
        assertThat(daEscondida).isEqualTo(
                resposta(dono, get(MESA + "/jogadas?antesDe={id}", jogo.getId(), inexistente)));
        assertThat(daEscondida).startsWith("404 ").contains("Jogada não encontrada.");

        // Nas rotas do Mestre o jogador para antes de qualquer busca
        for (String rota : List.of("/mostrar", "/anular")) {
            String corpo = "{\"visibilidade\":\"ABERTA\",\"motivo\":\"x\"}";
            String recusa = resposta(dono, post(MESA + "/jogadas/{id}" + rota, jogo.getId(), escondida).content(corpo))
                    .replace(escondida, "ID");
            assertThat(recusa).startsWith("403 ").isEqualTo(
                    resposta(dono, post(MESA + "/jogadas/{id}" + rota, jogo.getId(), inexistente).content(corpo))
                            .replace(inexistente, "ID"));
        }
    }

    @Test
    @DisplayName("anular a escondida: só o Mestre é avisado e o jogador não vê diferença")
    void anularEscondida() throws Exception {
        String escondida = idDaJogada("ESCONDIDA", "");
        Map<String, String> antes = tudoQueLe(dono);

        pedir(mestre, post(MESA + "/jogadas/{id}/anular", jogo.getId(), escondida).content("{\"motivo\":\"Errei\"}"));

        assertThat(enviados()).containsExactly(SO_MESTRE);
        assertThat(tudoQueLe(dono)).isEqualTo(antes);
    }

    @Test
    @DisplayName("só o total: o jogador não recebe dados, bônus, título, ficha nem o nome do NPC")
    void soOTotal() throws Exception {
        Long vilao = npc("Vilão Oculto");

        jogar(mestre, livre("SO_TOTAL", ",\"fichaId\":" + vilao + ",\"titulo\":\"Punhalada\",\"ajuste\":4"));
        assertThat(enviados()).containsExactly(TODOS);

        for (String lido : List.of(pedir(dono, get(MESA, jogo.getId())),
                pedir(dono, get(MESA + "/jogadas", jogo.getId())))) {
            Map<String, Object> jogada = JsonPath.read(lido, "$.jogadas[0]");
            assertThat(jogada).containsEntry("total", 9).containsEntry("soTotal", true).containsEntry("quem", "Mestre")
                    .containsOnlyKeys("id", "quem", "total", "em", "soTotal", "anulada");
            assertThat(lido).doesNotContain("Vilão", "Punhalada", "\"dados\"", "bonus", "ajuste", "fichaId");
        }
    }

    @Test
    @DisplayName("mostrada depois, entra no topo com a hora em que foi mostrada")
    void mostrarDepois() throws Exception {
        String escondida = idDaJogada("ESCONDIDA", "");
        String doMeio = idDaJogada("ABERTA", "");

        pedir(mestre, post(MESA + "/jogadas/{id}/mostrar", jogo.getId(), escondida)
                .content("{\"visibilidade\":\"SO_TOTAL\"}"));
        assertThat(enviados()).containsExactly(TODOS);
        String lido = pedir(dono, get(MESA + "/jogadas", jogo.getId()));
        assertThat(JsonPath.<List<String>>read(lido, "$.jogadas[*].id")).containsExactly(escondida, doMeio);
        String mostrada = JsonPath.read(lido, "$.jogadas[0].em");
        assertThat(LocalDateTime.parse(mostrada))
                .isAfter(LocalDateTime.parse(JsonPath.<String>read(lido, "$.jogadas[1].em")));

        // Abrir o resto não muda a hora; pedir mais fechado não volta atrás
        pedir(mestre, post(MESA + "/jogadas/{id}/mostrar", jogo.getId(), escondida)
                .content("{\"visibilidade\":\"ABERTA\"}"));
        assertThat(enviados()).containsExactly(TODOS);
        String voltar = pedir(mestre, post(MESA + "/jogadas/{id}/mostrar", jogo.getId(), escondida)
                .content("{\"visibilidade\":\"SO_TOTAL\"}"));
        assertThat(enviados()).isEmpty();
        assertThat(JsonPath.<String>read(voltar, "$.visibilidade")).isEqualTo("ABERTA");
        assertThat(JsonPath.<String>read(voltar, "$.em")).isEqualTo(mostrada);
    }

    @Test
    @DisplayName("NPC escondido à vista sai como Mestre; visível para todos, com o nome")
    void nomeDoNpc() throws Exception {
        Long vilao = npc("Vilão Oculto");
        jogar(mestre, livre("ABERTA", ",\"fichaId\":" + vilao));

        assertThat(JsonPath.<String>read(pedir(dono, get(MESA + "/jogadas", jogo.getId())), "$.jogadas[0].quem"))
                .isEqualTo("Mestre");
        assertThat(pedir(dono, get(MESA, jogo.getId()))).doesNotContain("Vilão");
        assertThat(JsonPath.<String>read(pedir(mestre, get(MESA + "/jogadas", jogo.getId())), "$.jogadas[0].quem"))
                .isEqualTo("Vilão Oculto");

        jdbc.update("update fichas set visivel_globalmente=true where id=?", vilao);

        assertThat(JsonPath.<String>read(pedir(dono, get(MESA + "/jogadas", jogo.getId())), "$.jogadas[0].quem"))
                .isEqualTo("Vilão Oculto");
    }

    @Test
    @DisplayName("jogador banido leva 403 em todas as rotas e não recebe aviso")
    void banido() throws Exception {
        String visivel = idDaJogada("ABERTA", "");
        jdbc.update("update jogo_participantes set status='BANIDO' where usuario_id=?", outro.getId());

        List<AbstractMockHttpServletRequestBuilder<?>> pedidos = List.of(
                get(MESA, jogo.getId()),
                get(MESA + "/jogadas", jogo.getId()),
                get(MESA + "/anteriores", jogo.getId()),
                post(MESA + "/entrar", jogo.getId()).content("{}"),
                post(MESA + "/sair", jogo.getId()),
                post(MESA + "/jogadas", jogo.getId()).content(livre(null, "")),
                post(MESA + "/jogadas/{id}/mostrar", jogo.getId(), visivel).content("{\"visibilidade\":\"ABERTA\"}"),
                post(MESA + "/jogadas/{id}/anular", jogo.getId(), visivel).content("{\"motivo\":\"x\"}"));
        for (var pedido : pedidos) {
            assertThat(resposta(outro, pedido.contentType("application/json"))).startsWith("403 ");
            assertThat(enviados()).isEmpty();
        }

        jogar(mestre, livre("ABERTA", ""));
        assertThat(enviados()).containsExactly("mesa [dono, mestre]");
    }

    @Test
    @DisplayName("13 horas sem jogada visível: a escondida de agora há pouco não segura a mesa aberta")
    void escondidaNaoSeguraAMesa() throws Exception {
        jogar(mestre, livre("ESCONDIDA", ""));
        jdbc.update("update mesas_online set ultima_visivel_em=? where jogo_id=?",
                LocalDateTime.now().minusHours(13), jogo.getId());

        assertThat(pedir(dono, get(MESA, jogo.getId()))).isEqualTo("{\"aberta\":false}");
        assertThat(pedir(mestre, get(MESA, jogo.getId()))).isEqualTo("{\"aberta\":false}");
    }

    @Test
    @DisplayName("duas jogadas ao mesmo tempo com a mesma chave geram uma só, com um sorteio")
    void mesmaChaveAoMesmoTempo() throws Exception {
        CountDownLatch primeiraSorteando = new CountDownLatch(1);
        CountDownLatch soltar = new CountDownLatch(1);
        when(dado.applyAsInt(anyInt())).thenAnswer(chamada -> {
            primeiraSorteando.countDown();
            soltar.await(5, TimeUnit.SECONDS);
            return 3;
        });
        String corpo = livre("ABERTA", "");
        ExecutorService duas = Executors.newFixedThreadPool(2);
        try {
            Future<String> primeira = duas.submit(() -> resposta(mestre,
                    post(MESA + "/jogadas", jogo.getId()).contentType("application/json").content(corpo)));
            assertThat(primeiraSorteando.await(10, TimeUnit.SECONDS)).isTrue();
            Future<String> segunda = duas.submit(() -> resposta(mestre,
                    post(MESA + "/jogadas", jogo.getId()).contentType("application/json").content(corpo)));
            // Tempo de a segunda chegar à trava enquanto a primeira ainda não gravou
            Thread.sleep(400);
            soltar.countDown();

            assertThat(primeira.get(20, TimeUnit.SECONDS)).startsWith("200 ");
            assertThat(segunda.get(20, TimeUnit.SECONDS)).isEqualTo(primeira.get());
        } finally {
            duas.shutdownNow();
        }
        verify(dado, times(1)).applyAsInt(anyInt());
        assertThat(jdbc.queryForObject("select count(*) from mesa_jogadas where jogo_id=?", Integer.class,
                jogo.getId())).isEqualTo(1);
    }

    private Long fichaDe(Usuario jogador, String nome) throws Exception {
        Long ficha = id(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\",\"jogadorId\":%d}"
                        .formatted(jogo.getId(), nome, jogador.getId())));
        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);
        return ficha;
    }

    private String chamar(Long ficha) throws Exception {
        String corpo = ("{\"chave\":\"%s\",\"fichaIds\":[%d],\"tipo\":\"LIVRE\",\"dificuldade\":9876,"
                + "\"livre\":{\"grupos\":[{\"faces\":20,\"quantos\":1}],\"soma\":0},\"titulo\":\"Salto\"}")
                .formatted(UUID.randomUUID(), ficha);
        return JsonPath.read(pedir(mestre, post(MESA + "/pedidos", jogo.getId()).content(corpo)), "$.pedidos[0].id");
    }

    @Test
    @DisplayName("antes de o chamado rolar, o outro jogador lê letra por letra o mesmo")
    void chamadaDeOutroNaoAparece() throws Exception {
        Long aria = fichaDe(dono, "Aria");
        Map<String, String> antes = tudoQueLe(outro);

        String pedido = chamar(aria);
        assertThat(enviados()).containsExactly("mesa [dono, mestre]");
        assertThat(tudoQueLe(outro)).isEqualTo(antes);

        pedir(dono, post(MESA + "/pedidos/{id}/agora-nao", jogo.getId(), pedido)
                .content("{\"fichaId\":" + aria + "}"));
        assertThat(tudoQueLe(outro)).isEqualTo(antes);
    }

    @Test
    @DisplayName("a dificuldade e quem quer rolar nunca saem no que o jogador lê")
    void dificuldadeEQueroRolar() throws Exception {
        Long aria = fichaDe(dono, "Aria");
        Long bram = fichaDe(outro, "Bram");
        pedir(outro, post(MESA + "/entrar", jogo.getId()).content("{\"fichaId\":" + bram + "}"));
        Map<String, String> antes = tudoQueLe(dono);

        pedir(outro, put(MESA + "/quero-rolar", jogo.getId()).content("{\"quer\":true}"));
        assertThat(enviados()).containsExactly(SO_MESTRE);
        assertThat(tudoQueLe(dono)).isEqualTo(antes);

        String pedido = chamar(aria);
        for (String lido : tudoQueLe(dono).values()) {
            assertThat(lido).doesNotContain("dificuldade", "9876", "querRolar", "respostas", "Bram\",\"situacao");
        }
        jogar(dono, livre(null, ",\"fichaId\":" + aria + ",\"pedidoId\":\"" + pedido + "\""));
        for (Usuario quem : List.of(dono, outro)) {
            for (String lido : tudoQueLe(quem).values()) {
                assertThat(lido).doesNotContain("dificuldade", "9876", "pedidoId", pedido, "respostas");
            }
        }
    }

    @Test
    @DisplayName("o dano não aparece na mesa de nenhum jogador e o colega nem é avisado")
    void danoNaoApareceParaOsJogadores() throws Exception {
        Long aria = fichaDe(dono, "Aria");
        jdbc.update("update ficha_vida set vida_total=50, vida_atual=50 where ficha_id=?", aria);
        String visivel = idDaJogada("ABERTA", "");
        Map<String, String> doDono = tudoQueLe(dono);
        Map<String, String> doColega = tudoQueLe(outro);

        pedir(mestre, post(MESA + "/danos", jogo.getId()).content(
                "{\"acaoId\":\"dano-secreto-1\",\"fichaId\":%d,\"valor\":7,\"jogadaId\":\"%s\"}"
                        .formatted(aria, visivel)));
        pedir(mestre, post(MESA + "/danos", jogo.getId()).content(
                "{\"acaoId\":\"dano-secreto-2\",\"fichaId\":%d,\"valor\":3}".formatted(aria)));
        assertThat(JsonPath.<List<String>>read(pedir(mestre, get(MESA, jogo.getId())),
                "$.danosSemJogada[*].acaoId")).containsExactly("dano-secreto-2");

        assertThat(enviados()).noneMatch(aviso -> aviso.contains("outro"));
        assertThat(tudoQueLe(outro)).isEqualTo(doColega);
        assertThat(tudoQueLe(dono)).isEqualTo(doDono);
    }
}
