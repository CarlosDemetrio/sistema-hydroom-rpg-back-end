package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.SessaoEncerradaRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@DisplayName("Mesa online: abrir, encerrar e quem está")
class MesaOnlineTest extends LigacaoTestBase {

    private static final String MESA = "/api/v1/jogos/{j}/mesa";
    private static final String TODOS = "mesa [dono, mestre, outro]";
    private static final String FECHADA = "{\"aberta\":false}";

    @Autowired private SessaoEncerradaRepository sessaoEncerradaRepository;

    private void ligarMesa(boolean ligada) throws Exception {
        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"partes\":{\"MESA_ONLINE\":" + ligada + "}}"));
    }

    private String abrir() throws Exception {
        return pedir(mestre, post(MESA + "/abrir", jogo.getId()));
    }

    private String ver(Usuario quem) throws Exception {
        return pedir(quem, get(MESA, jogo.getId()));
    }

    private String entrar(Usuario quem, Long ficha) throws Exception {
        return pedir(quem, post(MESA + "/entrar", jogo.getId()).content("{\"fichaId\":" + ficha + "}"));
    }

    private Long fichaDe(Usuario jogador, String nome) throws Exception {
        Long ficha = id(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\",\"jogadorId\":%d}"
                        .formatted(jogo.getId(), nome, jogador.getId())));
        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);
        return ficha;
    }

    private void recusado(Usuario quem, String rota, String corpo, int status, String mensagem) throws Exception {
        var pedido = post(MESA + rota, jogo.getId());
        if (corpo != null) pedido.content(corpo);
        var resposta = responder(quem, pedido);
        String texto = resposta.getContentAsString(StandardCharsets.UTF_8);
        assertThat(resposta.getStatus()).as(texto).isEqualTo(status);
        assertThat(JsonPath.<String>read(texto, "$.message")).isEqualTo(mensagem);
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("parte desligada: sem dica nas regras, mesa fechada e abrir é recusado")
    void desligada() throws Exception {
        String regras = pedir(mestre, get("/api/v1/jogos/{j}/regras", jogo.getId()));
        assertThat(JsonPath.<Boolean>read(regras, "$.partes.MESA_ONLINE")).isFalse();
        assertThat(regras).doesNotContain("mesaAberta");
        assertThat(ver(dono)).isEqualTo(FECHADA);

        recusado(mestre, "/abrir", null, 422, "A mesa online está desligada neste jogo.");
    }

    @Test
    @DisplayName("abrir avisa a mesa toda; abrir de novo devolve a mesma, sem aviso")
    void abrirUmaVez() throws Exception {
        ligarMesa(true);
        assertThat(JsonPath.<Boolean>read(pedir(dono, get("/api/v1/jogos/{j}/regras", jogo.getId())),
                "$.mesaAberta")).isFalse();

        String aberta = abrir();
        assertThat(enviados()).containsExactly(TODOS);
        assertThat(JsonPath.<List<String>>read(aberta, "$.pessoas[*].nome")).containsExactly("Mestre");
        assertThat(JsonPath.<Boolean>read(aberta, "$.entrei")).isTrue();
        assertThat(JsonPath.<Boolean>read(aberta, "$.rolagemLivre")).isFalse();
        assertThat(JsonPath.<Boolean>read(pedir(dono, get("/api/v1/jogos/{j}/regras", jogo.getId())),
                "$.mesaAberta")).isTrue();

        String codigo = JsonPath.read(aberta, "$.codigo");
        assertThat(JsonPath.<String>read(abrir(), "$.codigo")).isEqualTo(codigo);
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("jogador entra só com a própria ficha, e os outros veem nome e foto")
    void entrarESair() throws Exception {
        Long minha = fichaDe(dono, "Aria");
        Long alheia = fichaDe(outro, "Bram");
        ligarMesa(true);
        abrir();

        recusado(dono, "/entrar", "{}", 422, "Este personagem não está em jogo.");
        recusado(dono, "/entrar", "{\"fichaId\":" + alheia + "}", 404, "Personagem não encontrado.");
        jdbc.update("update fichas set status='MORTA' where id=?", minha);
        recusado(dono, "/entrar", "{\"fichaId\":" + minha + "}", 422, "Este personagem não está em jogo.");
        jdbc.update("update fichas set status='ATIVA' where id=?", minha);

        entrar(dono, minha);
        assertThat(enviados()).containsExactly(TODOS);
        entrar(dono, minha);
        assertThat(enviados()).isEmpty();

        String doOutro = ver(outro);
        assertThat(JsonPath.<List<String>>read(doOutro, "$.pessoas[*].nome")).containsExactly("Mestre", "Aria");
        assertThat(JsonPath.<Boolean>read(doOutro, "$.entrei")).isFalse();
        assertThat(doOutro).doesNotContain("fichaId", "conta", "querRolar", "pedidos", dono.getEmail(), "\"dono\"");

        String doMestre = ver(mestre);
        assertThat(JsonPath.<List<Integer>>read(doMestre, "$.pessoas[*].fichaId")).containsExactly(minha.intValue());
        assertThat(JsonPath.<String>read(doMestre, "$.pessoas[1].conta")).isEqualTo("dono");
        assertThat(JsonPath.<Boolean>read(ver(dono), "$.pessoas[1].eu")).isTrue();

        pedir(dono, post(MESA + "/sair", jogo.getId()));
        assertThat(enviados()).containsExactly(TODOS);
        assertThat(JsonPath.<List<String>>read(ver(outro), "$.pessoas[*].nome")).containsExactly("Mestre");
        pedir(outro, post(MESA + "/sair", jogo.getId()));
        assertThat(enviados()).isEmpty();

        entrar(dono, minha);
        assertThat(enviados()).containsExactly(TODOS);
    }

    @Test
    @DisplayName("quem deixa de ser aprovado some da lista")
    void soAprovados() throws Exception {
        Long minha = fichaDe(dono, "Aria");
        ligarMesa(true);
        abrir();
        entrar(dono, minha);

        jdbc.update("update jogo_participantes set status='BANIDO' where usuario_id=?", dono.getId());

        assertThat(JsonPath.<List<String>>read(ver(outro), "$.pessoas[*].nome")).containsExactly("Mestre");
    }

    @Test
    @DisplayName("rolagem livre avisa só quando muda, e a mesa seguinte repete a escolha")
    void rolagemLivre() throws Exception {
        ligarMesa(true);
        abrir();
        var livre = "{\"livre\":true}";

        pedir(mestre, put(MESA + "/rolagem-livre", jogo.getId()).content(livre));
        assertThat(enviados()).containsExactly(TODOS);
        pedir(mestre, put(MESA + "/rolagem-livre", jogo.getId()).content(livre));
        assertThat(enviados()).isEmpty();

        pedir(mestre, post(MESA + "/encerrar", jogo.getId()));
        assertThat(JsonPath.<Boolean>read(abrir(), "$.rolagemLivre")).isTrue();
    }

    @Test
    @DisplayName("encerrada, todos veem fechada, entrar dá 409 e a sessão do jogo não é encerrada")
    void encerrar() throws Exception {
        Long minha = fichaDe(dono, "Aria");
        ligarMesa(true);
        abrir();

        assertThat(pedir(mestre, post(MESA + "/encerrar", jogo.getId()))).isEqualTo(FECHADA);
        assertThat(enviados()).containsExactly(TODOS);
        assertThat(pedir(mestre, post(MESA + "/encerrar", jogo.getId()))).isEqualTo(FECHADA);
        assertThat(enviados()).isEmpty();

        for (Usuario quem : List.of(mestre, dono, outro)) {
            assertThat(ver(quem)).isEqualTo(FECHADA);
        }
        recusado(dono, "/entrar", "{\"fichaId\":" + minha + "}", 409, "A mesa online está encerrada.");
        assertThat(sessaoEncerradaRepository.findFirstByJogoIdAndDesfeitaFalseOrderByIdDesc(jogo.getId())).isEmpty();
    }

    @Test
    @DisplayName("12 horas sem nada visível: conta como fechada, e abrir cria outra")
    void vencida() throws Exception {
        ligarMesa(true);
        String codigo = JsonPath.read(abrir(), "$.codigo");
        jdbc.update("update mesas_online set ultima_visivel_em=? where jogo_id=?",
                LocalDateTime.now().minusHours(13), jogo.getId());

        assertThat(ver(dono)).isEqualTo(FECHADA);
        String nova = abrir();

        assertThat(enviados()).containsExactly(TODOS);
        assertThat(JsonPath.<String>read(nova, "$.codigo")).isNotEqualTo(codigo);
        assertThat(jdbc.queryForObject("select count(*) from mesas_online where jogo_id=? and encerrada_em is null",
                Integer.class, jogo.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("desligar a parte fecha a mesa para quem olha")
    void desligarFecha() throws Exception {
        ligarMesa(true);
        abrir();

        ligarMesa(false);

        assertThat(ver(dono)).isEqualTo(FECHADA);
    }

    @Test
    @DisplayName("ligada: a duplicação copia a escolha, e o arquivo exportado não a leva")
    void copiaENaoViaja() throws Exception {
        ligarMesa(true);
        abrir();
        String arquivo = pedir(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()));
        assertThat(arquivo).doesNotContain("MESA_ONLINE");

        String copia = pedir(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia %s\"}".formatted(jogo.getId())));
        Long outroJogo = ((Number) JsonPath.read(copia, "$.jogoId")).longValue();
        String regras = pedir(mestre, get("/api/v1/jogos/{j}/regras", outroJogo));
        assertThat(JsonPath.<Boolean>read(regras, "$.partes.MESA_ONLINE")).isTrue();
        assertThat(JsonPath.<Boolean>read(regras, "$.mesaAberta")).as("a mesa aberta não é copiada").isFalse();

        // Importar o arquivo não desliga a mesa de quem já a ligou
        pedir(mestre, post("/api/v1/jogos/{j}/config/import", outroJogo).content(arquivo));
        assertThat(JsonPath.<Boolean>read(pedir(mestre, get("/api/v1/jogos/{j}/regras", outroJogo)),
                "$.partes.MESA_ONLINE")).isTrue();
    }
}
