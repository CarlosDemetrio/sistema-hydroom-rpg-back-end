package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Mesa online: dano com desfazer")
class MesaDanoTest extends LigacaoTestBase {

    private static final String MESA = "/api/v1/jogos/{j}/mesa";

    private Long aria;
    private String jogada;

    @BeforeEach
    void abrirMesa() throws Exception {
        aria = id(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Aria\",\"jogadorId\":%d}"
                        .formatted(jogo.getId(), dono.getId())));
        jdbc.update("update fichas set status='ATIVA' where id=?", aria);
        darVida(aria);
        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"MESA_ONLINE\":true}}"));
        pedir(mestre, post(MESA + "/abrir", jogo.getId()));
        jogada = JsonPath.read(pedir(mestre, post(MESA + "/jogadas", jogo.getId()).content(
                "{\"chave\":\"%s\",\"tipo\":\"LIVRE\",\"livre\":{\"grupos\":[{\"faces\":6,\"quantos\":2}],\"soma\":0},\"fisicos\":[6,6]}"
                        .formatted(UUID.randomUUID()))), "$.id");
    }

    private void darVida(Long ficha) {
        jdbc.update("update ficha_vida set vida_total=50, vida_atual=50 where ficha_id=?", ficha);
    }

    private int vida(Long ficha) {
        return jdbc.queryForObject("select vida_atual from ficha_vida where ficha_id=?", Integer.class, ficha);
    }

    private static String acao() {
        return UUID.randomUUID().toString().substring(0, 36);
    }

    private String corpo(String acaoId, Long ficha, String daJogada) {
        return "{\"acaoId\":\"%s\",\"fichaId\":%d,\"valor\":12%s}".formatted(acaoId, ficha,
                daJogada == null ? "" : ",\"jogadaId\":\"" + daJogada + "\"");
    }

    private String aplicar(String acaoId, Long ficha) throws Exception {
        return pedir(mestre, post(MESA + "/danos", jogo.getId()).content(corpo(acaoId, ficha, jogada)));
    }

    private String desfazer(String dano) throws Exception {
        return pedir(mestre, post(MESA + "/danos/{id}/desfazer", jogo.getId(), dano)
                .content("{\"acaoId\":\"" + acao() + "\"}"));
    }

    private String jogadasDoMestre() throws Exception {
        return pedir(mestre, get(MESA + "/jogadas", jogo.getId()));
    }

    private void recusado(Usuario quem, String rota, String corpo, int status, String mensagem) throws Exception {
        var resposta = responder(quem, post(MESA + rota, jogo.getId()).content(corpo));
        String texto = resposta.getContentAsString(StandardCharsets.UTF_8);
        assertThat(resposta.getStatus()).as(texto).isEqualTo(status);
        if (mensagem != null) assertThat(JsonPath.<String>read(texto, "$.message")).isEqualTo(mensagem);
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("12 de dano tira 12, e repetir a ação não tira de novo")
    void aplicarUmaVez() throws Exception {
        String acaoId = acao();

        String dano = aplicar(acaoId, aria);

        assertThat(enviados()).hasSize(2);
        assertThat(enviados().get(0)).startsWith("ficha/estado [dono, mestre]");
        assertThat(enviados().get(1)).isEqualTo("mesa [mestre]");
        assertThat(vida(aria)).isEqualTo(38);
        assertThat(JsonPath.<String>read(dano, "$.nome")).isEqualTo("Aria");
        assertThat(JsonPath.<Integer>read(dano, "$.valor")).isEqualTo(12);
        assertThat(JsonPath.<Boolean>read(dano, "$.desfeito")).isFalse();
        assertThat(JsonPath.<Boolean>read(dano, "$.podeDesfazer")).isTrue();

        assertThat(aplicar(acaoId, aria)).isEqualTo(dano);
        assertThat(enviados()).isEmpty();
        assertThat(vida(aria)).isEqualTo(38);
        assertThat(JsonPath.<List<Object>>read(jogadasDoMestre(), "$.jogadas[0].danos")).hasSize(1);
    }

    @Test
    @DisplayName("desfazer devolve e marca desfeito; a segunda vez diz que já foi")
    void desfazerUmaVez() throws Exception {
        String acaoId = acao();
        aplicar(acaoId, aria);

        String desfeito = desfazer(acaoId);

        assertThat(enviados()).last().isEqualTo("mesa [mestre]");
        assertThat(vida(aria)).isEqualTo(50);
        assertThat(JsonPath.<Boolean>read(desfeito, "$.desfeito")).isTrue();
        assertThat(JsonPath.<Boolean>read(desfeito, "$.podeDesfazer")).isFalse();
        assertThat(JsonPath.<Boolean>read(jogadasDoMestre(), "$.jogadas[0].danos[0].desfeito")).isTrue();

        String outraVez = desfazer(acaoId);
        assertThat(enviados()).isEmpty();
        assertThat(JsonPath.<String>read(outraVez, "$.motivo")).isEqualTo("Essa mudança já foi desfeita.");
        assertThat(vida(aria)).isEqualTo(50);
    }

    @Test
    @DisplayName("desfeito pela aba Sessão aparece desfeito na mesa")
    void desfeitoPelaRotaAntiga() throws Exception {
        String acaoId = acao();
        aplicar(acaoId, aria);

        pedir(mestre, post("/api/v1/fichas/{f}/sessao/acoes", aria).content(
                "{\"acoes\":[{\"id\":\"%s\",\"tipo\":\"DESFAZER\",\"alvo\":\"%s\"}]}".formatted(acao(), acaoId)));

        String lido = jogadasDoMestre();
        assertThat(JsonPath.<Boolean>read(lido, "$.jogadas[0].danos[0].desfeito")).isTrue();
        assertThat(JsonPath.<Boolean>read(lido, "$.jogadas[0].danos[0].podeDesfazer")).isFalse();
    }

    @Test
    @DisplayName("desfazer funciona com a mesa encerrada; aplicar não")
    void mesaEncerrada() throws Exception {
        String acaoId = acao();
        aplicar(acaoId, aria);
        pedir(mestre, post(MESA + "/encerrar", jogo.getId()));

        recusado(mestre, "/danos", corpo(acao(), aria, jogada), 409, "A mesa online está encerrada.");
        desfazer(acaoId);

        assertThat(vida(aria)).isEqualTo(50);
    }

    @Test
    @DisplayName("NPC recebe dano, mesmo sem jogada")
    void npc() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId())));
        jdbc.update("update fichas set status='ATIVA' where id=?", npc);
        darVida(npc);

        pedir(mestre, post(MESA + "/danos", jogo.getId()).content(corpo(acao(), npc, null)));

        assertThat(vida(npc)).isEqualTo(38);
    }

    @Test
    @DisplayName("ficha ou jogada de outro jogo do mesmo Mestre dá 404 e a vida não muda")
    void outroJogo() throws Exception {
        Long outroJogo = id(mestre, post("/api/v1/jogos").content("{\"nome\":\"Outra mesa " + acao() + "\"}"));
        Long alheia = id(mestre, post("/api/v1/jogos/{j}/npcs", outroJogo)
                .content("{\"jogoId\":%d,\"nome\":\"De lá\"}".formatted(outroJogo)));
        jdbc.update("update fichas set status='ATIVA' where id=?", alheia);
        darVida(alheia);

        recusado(mestre, "/danos", corpo(acao(), alheia, jogada), 404, "Personagem não encontrado.");
        recusado(mestre, "/danos", corpo(acao(), aria, UUID.randomUUID().toString()), 404, "Jogada não encontrada.");
        recusado(mestre, "/danos/" + acao() + "/desfazer", "{\"acaoId\":\"" + acao() + "\"}", 404,
                "Dano não encontrado.");

        assertThat(vida(alheia)).isEqualTo(50);
        assertThat(vida(aria)).isEqualTo(50);
    }

    @Test
    @DisplayName("ação que é de outra ficha é recusada e o dano que existia fica igual")
    void acaoDeOutraFicha() throws Exception {
        String acaoId = acao();
        aplicar(acaoId, aria);
        var antes = linha(acaoId);
        Long alheia = npcDeOutroJogo();

        var resposta = responder(mestre, post(MESA + "/danos", jogoDe(alheia)).content(corpo(acaoId, alheia, null)));

        assertThat(resposta.getStatus()).isBetween(400, 499);
        assertThat(vida(alheia)).isEqualTo(50);
        assertThat(linha(acaoId)).isEqualTo(antes);
    }

    @Test
    @DisplayName("com a ação antiga já apagada, a mesma chave em outro jogo não toma o dano que existia")
    void acaoApagadaNaoSobrescreve() throws Exception {
        String acaoId = acao();
        aplicar(acaoId, aria);
        var antes = linha(acaoId);
        jdbc.update("delete from ficha_acoes_sessao where id=?", acaoId);
        Long alheia = npcDeOutroJogo();

        pedir(mestre, post(MESA + "/danos", jogoDe(alheia)).content(corpo(acaoId, alheia, null)));

        assertThat(linha(acaoId)).isEqualTo(antes);
    }

    @Test
    @DisplayName("o Mestre relê os dez últimos danos sem jogada da mesa atual, do mais novo para o mais antigo")
    void danosSemJogada() throws Exception {
        aplicar(acao(), aria);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            String acaoId = acao();
            pedir(mestre, post(MESA + "/danos", jogo.getId())
                    .content("{\"acaoId\":\"%s\",\"fichaId\":%d,\"valor\":1}".formatted(acaoId, aria)));
            ids.addFirst(acaoId);
        }
        desfazer(ids.getFirst());

        String lido = pedir(mestre, get(MESA, jogo.getId()));
        assertThat(JsonPath.<List<String>>read(lido, "$.danosSemJogada[*].acaoId")).isEqualTo(ids.subList(0, 10));
        assertThat(JsonPath.<Boolean>read(lido, "$.danosSemJogada[0].desfeito")).isTrue();
        assertThat(JsonPath.<Boolean>read(lido, "$.danosSemJogada[1].podeDesfazer")).isTrue();

        pedir(mestre, post(MESA + "/encerrar", jogo.getId()));
        pedir(mestre, post(MESA + "/abrir", jogo.getId()));
        assertThat(JsonPath.<List<Object>>read(pedir(mestre, get(MESA, jogo.getId())), "$.danosSemJogada")).isEmpty();
    }

    private Long npcDeOutroJogo() throws Exception {
        Long outroJogo = id(mestre, post("/api/v1/jogos").content("{\"nome\":\"Outra mesa " + acao() + "\"}"));
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", outroJogo)
                .content("{\"jogoId\":%d,\"nome\":\"De lá\"}".formatted(outroJogo)));
        jdbc.update("update fichas set status='ATIVA' where id=?", npc);
        darVida(npc);
        pedir(mestre, put("/api/v1/jogos/{j}/regras", outroJogo).content("{\"partes\":{\"MESA_ONLINE\":true}}"));
        pedir(mestre, post(MESA + "/abrir", outroJogo));
        return npc;
    }

    private Long jogoDe(Long ficha) {
        return jdbc.queryForObject("select jogo_id from fichas where id=?", Long.class, ficha);
    }

    private Map<String, Object> linha(String acaoId) {
        return jdbc.queryForMap("select * from mesa_danos where acao_id=?", acaoId);
    }

    @Test
    @DisplayName("jogador não aplica nem desfaz, e o que ele lê não tem danos")
    void soOMestre() throws Exception {
        String acaoId = acao();
        aplicar(acaoId, aria);

        recusado(dono, "/danos", corpo(acao(), aria, jogada), 403, null);
        recusado(dono, "/danos/" + acaoId + "/desfazer", "{\"acaoId\":\"" + acao() + "\"}", 403, null);
        for (String lido : List.of(pedir(dono, get(MESA, jogo.getId())),
                pedir(dono, get(MESA + "/jogadas", jogo.getId())))) {
            assertThat(lido).doesNotContain("danos", acaoId);
        }
        assertThat(vida(aria)).isEqualTo(38);
    }
}
