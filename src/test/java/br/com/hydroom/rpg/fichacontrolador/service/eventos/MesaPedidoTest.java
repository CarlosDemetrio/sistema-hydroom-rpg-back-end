package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.DadoDoConflito;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Mesa online: o Mestre chama")
class MesaPedidoTest extends LigacaoTestBase {

    private static final String MESA = "/api/v1/jogos/{j}/mesa";
    private static final String SO_MESTRE = "mesa [mestre]";
    private static final String TODOS = "mesa [dono, mestre, outro]";
    private static final String DONO_E_MESTRE = "mesa [dono, mestre]";

    @MockitoBean private DadoDoConflito dado;

    private Long doDono;
    private Long doOutro;
    private Long aptidao;
    private Long bonus;

    @BeforeEach
    void abrirMesa() throws Exception {
        when(dado.applyAsInt(anyInt())).thenReturn(3);
        doDono = fichaDe(dono, "Aria");
        doOutro = fichaDe(outro, "Bram");
        aptidao = jdbc.queryForObject("select min(aptidao_config_id) from ficha_aptidoes where ficha_id=?",
                Long.class, doDono);
        bonus = jdbc.queryForObject("select min(bonus_config_id) from ficha_bonus where ficha_id=?",
                Long.class, doDono);
        jdbc.update("update ficha_aptidoes set total=6 where ficha_id=?", doDono);
        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"MESA_ONLINE\":true}}"));
        pedir(mestre, post(MESA + "/abrir", jogo.getId()));
    }

    private Long fichaDe(Usuario jogador, String nome) throws Exception {
        Long ficha = id(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\",\"jogadorId\":%d}"
                        .formatted(jogo.getId(), nome, jogador.getId())));
        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);
        return ficha;
    }

    private static String chave() {
        return UUID.randomUUID().toString();
    }

    private String chamadaDeAptidao(String chave, Long... fichas) {
        String ids = Stream.of(fichas).map(String::valueOf).collect(Collectors.joining(","));
        return ("{\"chave\":\"%s\",\"fichaIds\":[%s],\"tipo\":\"APTIDAO\",\"configId\":%d,\"ajuste\":-2,"
                + "\"dificuldade\":15}").formatted(chave, ids, aptidao);
    }

    /** O corpo do jogador mente sobre o teste e o ajuste: a chamada é quem manda. */
    private String resposta(String chave, Long ficha, String pedido, String mais) {
        return "{\"chave\":\"%s\",\"fichaId\":%d,\"tipo\":\"BONUS\",\"configId\":%d,\"ajuste\":50,\"pedidoId\":\"%s\"%s}"
                .formatted(chave, ficha, bonus, pedido, mais);
    }

    private String chamar(Long... fichas) throws Exception {
        String estado = pedir(mestre, post(MESA + "/pedidos", jogo.getId())
                .content(chamadaDeAptidao(chave(), fichas)));
        return JsonPath.read(estado, "$.pedidos[0].id");
    }

    private String ver(Usuario quem) throws Exception {
        return pedir(quem, get(MESA, jogo.getId()));
    }

    private void entrar(Usuario quem, Long ficha) throws Exception {
        pedir(quem, post(MESA + "/entrar", jogo.getId()).content("{\"fichaId\":" + ficha + "}"));
    }

    private String rolar(Usuario quem, String corpo) throws Exception {
        return pedir(quem, post(MESA + "/jogadas", jogo.getId()).content(corpo));
    }

    private void recusado(Usuario quem, String rota, String corpo, int status, String mensagem) throws Exception {
        var pedido = post(MESA + rota, jogo.getId());
        if (corpo != null) pedido.content(corpo);
        var resposta = responder(quem, pedido);
        String texto = resposta.getContentAsString(StandardCharsets.UTF_8);
        assertThat(resposta.getStatus()).as(texto).isEqualTo(status);
        if (mensagem != null) assertThat(JsonPath.<String>read(texto, "$.message")).isEqualTo(mensagem);
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("chamar só um: avisa ele e o Mestre, e o outro não fica sabendo")
    void chamarUm() throws Exception {
        String antesDoOutro = ver(outro);

        String doMestre = pedir(mestre, post(MESA + "/pedidos", jogo.getId())
                .content(chamadaDeAptidao(chave(), doDono)));
        assertThat(enviados()).containsExactly(DONO_E_MESTRE);
        assertThat(ver(outro)).isEqualTo(antesDoOutro);

        String doDonoLe = ver(dono);
        assertThat(doDonoLe).doesNotContain("dificuldade", "pedidos", "respostas", "Bram");
        assertThat(JsonPath.<Integer>read(doDonoLe, "$.chamadas[0].fichaId")).isEqualTo(doDono.intValue());
        assertThat(JsonPath.<Integer>read(doDonoLe, "$.chamadas[0].ajuste")).isEqualTo(-2);
        assertThat(JsonPath.<String>read(doDonoLe, "$.chamadas[0].tipo")).isEqualTo("APTIDAO");
        assertThat(JsonPath.<Integer>read(doDonoLe, "$.chamadas[0].configId")).isEqualTo(aptidao.intValue());

        assertThat(JsonPath.<String>read(doMestre, "$.pedidos[0].tipo")).isEqualTo("APTIDAO");
        assertThat(JsonPath.<Integer>read(doMestre, "$.pedidos[0].configId")).isEqualTo(aptidao.intValue());

        assertThat(JsonPath.<Integer>read(doMestre, "$.pedidos[0].dificuldade")).isEqualTo(15);
        assertThat(JsonPath.<String>read(doMestre, "$.pedidos[0].respostas[0].nome")).isEqualTo("Aria");
        assertThat(JsonPath.<String>read(doMestre, "$.pedidos[0].respostas[0].situacao")).isEqualTo("ESPERANDO");
    }

    @Test
    @DisplayName("a mesma chave não chama de novo")
    void mesmaChaveNaChamada() throws Exception {
        String corpo = chamadaDeAptidao(chave(), doDono, doOutro);
        pedir(mestre, post(MESA + "/pedidos", jogo.getId()).content(corpo));
        String repetida = pedir(mestre, post(MESA + "/pedidos", jogo.getId()).content(corpo));

        assertThat(enviados()).isEmpty();
        assertThat(JsonPath.<List<String>>read(repetida, "$.pedidos[*].id")).hasSize(1);
        assertThat(JsonPath.<List<String>>read(repetida, "$.pedidos[0].respostas[*].nome"))
                .containsExactly("Aria", "Bram");
    }

    @Test
    @DisplayName("uma ficha ruim recusa a chamada inteira")
    void fichaRuim() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId())));
        jdbc.update("update fichas set status='ATIVA' where id=?", npc);

        recusado(mestre, "/pedidos", chamadaDeAptidao(chave(), doDono, npc), 404, "Personagem não encontrado.");
        recusado(mestre, "/pedidos", chamadaDeAptidao(chave(), doDono, 999999L), 404, "Personagem não encontrado.");
        recusado(mestre, "/pedidos", chamadaDeAptidao(chave(), doDono, doDono), 400, null);
        jdbc.update("update fichas set status='MORTA' where id=?", doOutro);
        recusado(mestre, "/pedidos", chamadaDeAptidao(chave(), doDono, doOutro), 422,
                "Este personagem não está em jogo.");
        jdbc.update("update fichas set status='ATIVA' where id=?", doOutro);
        jdbc.update("delete from ficha_aptidoes where ficha_id=? and aptidao_config_id=?", doOutro, aptidao);
        recusado(mestre, "/pedidos", chamadaDeAptidao(chave(), doDono, doOutro), 422,
                "Este personagem não tem esse teste.");

        assertThat(jdbc.queryForObject("select count(*) from mesa_pedidos where jogo_id=?", Integer.class,
                jogo.getId())).isZero();
        recusado(dono, "/pedidos", chamadaDeAptidao(chave(), doDono), 403, null);
    }

    @Test
    @DisplayName("a resposta usa o teste e o ajuste da chamada, mesmo sem rolagem livre")
    void responder() throws Exception {
        String pedido = chamar(doDono);

        String jogada = rolar(dono, resposta(chave(), doDono, pedido, ",\"visibilidade\":\"ESCONDIDA\""));

        assertThat(enviados()).containsExactly(TODOS);
        assertThat(JsonPath.<String>read(jogada, "$.tipo")).isEqualTo("APTIDAO");
        assertThat(JsonPath.<Integer>read(jogada, "$.ajuste")).isEqualTo(-2);
        assertThat(JsonPath.<Integer>read(jogada, "$.total")).isEqualTo(3 + 6 - 2);
        assertThat(jogada).doesNotContain("pedidoId", "dificuldade");
        assertThat(JsonPath.<List<Object>>read(ver(dono), "$.chamadas")).isEmpty();

        String doMestre = ver(mestre);
        assertThat(JsonPath.<String>read(doMestre, "$.jogadas[0].pedidoId")).isEqualTo(pedido);
        assertThat(JsonPath.<String>read(doMestre, "$.jogadas[0].visibilidade")).isEqualTo("ABERTA");
        assertThat(JsonPath.<String>read(doMestre, "$.pedidos[0].respostas[0].situacao")).isEqualTo("ROLOU");
        assertThat(JsonPath.<String>read(doMestre, "$.pedidos[0].respostas[0].jogadaId"))
                .isEqualTo(JsonPath.<String>read(jogada, "$.id"));
    }

    @Test
    @DisplayName("segunda resposta: 409 com chave nova e a mesma jogada com a mesma chave")
    void respondidaUmaVez() throws Exception {
        String pedido = chamar(doDono);
        String chave = chave();
        String primeira = rolar(dono, resposta(chave, doDono, pedido, ""));

        assertThat(rolar(dono, resposta(chave, doDono, pedido, ""))).isEqualTo(primeira);
        recusado(dono, "/jogadas", resposta(chave(), doDono, pedido, ""), 409, "Esta chamada já foi respondida.");
    }

    @Test
    @DisplayName("quem não foi chamado não acha a chamada; cancelada dá 409")
    void naoChamadoECancelada() throws Exception {
        String pedido = chamar(doDono);

        recusado(outro, "/jogadas", resposta(chave(), doOutro, pedido, ""), 404, "Chamada não encontrada.");
        recusado(outro, "/jogadas", resposta(chave(), doOutro, chave(), ""), 404, "Chamada não encontrada.");
        recusado(outro, "/pedidos/" + pedido + "/agora-nao", "{\"fichaId\":" + doOutro + "}", 404,
                "Chamada não encontrada.");
        recusado(outro, "/pedidos/" + pedido + "/agora-nao", "{\"fichaId\":" + doDono + "}", 404,
                "Chamada não encontrada.");

        pedir(mestre, post(MESA + "/pedidos/{id}/cancelar", jogo.getId(), pedido));
        assertThat(enviados()).containsExactly(DONO_E_MESTRE);
        pedir(mestre, post(MESA + "/pedidos/{id}/cancelar", jogo.getId(), pedido));
        assertThat(enviados()).isEmpty();

        recusado(dono, "/jogadas", resposta(chave(), doDono, pedido, ""), 409, "O Mestre cancelou este pedido.");
        assertThat(JsonPath.<List<Object>>read(ver(dono), "$.chamadas")).isEmpty();
        assertThat(JsonPath.<List<Object>>read(ver(mestre), "$.pedidos")).isEmpty();
    }

    @Test
    @DisplayName("agora não: só o Mestre é avisado, e a pessoa ainda pode rolar")
    void agoraNao() throws Exception {
        String pedido = chamar(doDono);
        var naoAgora = post(MESA + "/pedidos/{id}/agora-nao", jogo.getId(), pedido)
                .content("{\"fichaId\":" + doDono + "}");

        pedir(dono, naoAgora);
        assertThat(enviados()).containsExactly(SO_MESTRE);
        pedir(dono, post(MESA + "/pedidos/{id}/agora-nao", jogo.getId(), pedido)
                .content("{\"fichaId\":" + doDono + "}"));
        assertThat(enviados()).isEmpty();
        assertThat(JsonPath.<List<Object>>read(ver(dono), "$.chamadas")).hasSize(1);
        assertThat(JsonPath.<String>read(ver(mestre), "$.pedidos[0].respostas[0].situacao")).isEqualTo("AGORA_NAO");

        rolar(dono, resposta(chave(), doDono, pedido, ""));
        recusado(dono, "/pedidos/" + pedido + "/agora-nao", "{\"fichaId\":" + doDono + "}", 409,
                "Esta chamada já foi respondida.");
    }

    @Test
    @DisplayName("a chamada que o jogador lê traz a situação, e só a dele")
    void chamadaTrazASituacaoDeQuemLe() throws Exception {
        String pedido = chamar(doDono, doOutro);
        assertThat(JsonPath.<List<String>>read(ver(dono), "$.chamadas[*].situacao")).containsExactly("ESPERANDO");

        pedir(outro, post(MESA + "/pedidos/{id}/agora-nao", jogo.getId(), pedido)
                .content("{\"fichaId\":" + doOutro + "}"));

        assertThat(JsonPath.<List<String>>read(ver(outro), "$.chamadas[*].situacao")).containsExactly("AGORA_NAO");
        assertThat(JsonPath.<List<String>>read(ver(dono), "$.chamadas[*].situacao")).containsExactly("ESPERANDO");
        assertThat(ver(dono)).doesNotContain("AGORA_NAO");
    }

    @Test
    @DisplayName("quero rolar: avisa só o Mestre, uma vez, e some quando a pessoa é chamada")
    void queroRolar() throws Exception {
        var quero = "{\"quer\":true}";
        var antesDeEntrar = responder(dono, put(MESA + "/quero-rolar", jogo.getId()).content(quero));
        assertThat(antesDeEntrar.getStatus()).isEqualTo(409);
        assertThat(antesDeEntrar.getContentAsString(StandardCharsets.UTF_8)).contains("Entre na mesa primeiro.");
        entrar(dono, doDono);
        String antesDoOutro = ver(outro);

        pedir(dono, put(MESA + "/quero-rolar", jogo.getId()).content(quero));
        assertThat(enviados()).containsExactly(SO_MESTRE);
        pedir(dono, put(MESA + "/quero-rolar", jogo.getId()).content(quero));
        assertThat(enviados()).isEmpty();
        assertThat(ver(outro)).isEqualTo(antesDoOutro).doesNotContain("querRolar");
        assertThat(JsonPath.<Boolean>read(ver(dono), "$.queroRolar")).isTrue();
        assertThat(JsonPath.<Boolean>read(ver(mestre), "$.pessoas[1].querRolar")).isTrue();

        chamar(doDono);
        assertThat(JsonPath.<Boolean>read(ver(dono), "$.queroRolar")).isFalse();
    }

    @Test
    @DisplayName("encerrar cancela o que estava esperando")
    void encerrarCancela() throws Exception {
        String pedido = chamar(doDono);

        pedir(mestre, post(MESA + "/encerrar", jogo.getId()));

        assertThat(jdbc.queryForObject("select count(*) from mesa_pedidos where id=? and cancelado_em is not null",
                Integer.class, pedido)).isEqualTo(1);
    }

    @Test
    @DisplayName("abrir outra cancela o que ficou esperando na mesa vencida")
    void abrirCancelaDaVencida() throws Exception {
        String pedido = chamar(doDono);
        jdbc.update("update mesas_online set ultima_visivel_em=? where jogo_id=?",
                java.time.LocalDateTime.now().minusHours(13), jogo.getId());

        pedir(mestre, post(MESA + "/abrir", jogo.getId()));

        assertThat(jdbc.queryForObject("select count(*) from mesa_pedidos where id=? and cancelado_em is not null",
                Integer.class, pedido)).isEqualTo(1);
    }

    @Test
    @DisplayName("o Mestre digita o dado físico pelo jogador")
    void mestreDigita() throws Exception {
        String pedido = chamar(doDono);

        String jogada = rolar(mestre, resposta(chave(), doDono, pedido, ",\"fisicos\":[17]"));

        assertThat(JsonPath.<Integer>read(jogada, "$.total")).isEqualTo(17 + 6 - 2);
        assertThat(JsonPath.<Boolean>read(jogada, "$.fisico")).isTrue();
        assertThat(JsonPath.<String>read(jogada, "$.visibilidade")).isEqualTo("ABERTA");
        assertThat(JsonPath.<String>read(ver(dono), "$.jogadas[0].quem")).isEqualTo("Aria");
    }
}
