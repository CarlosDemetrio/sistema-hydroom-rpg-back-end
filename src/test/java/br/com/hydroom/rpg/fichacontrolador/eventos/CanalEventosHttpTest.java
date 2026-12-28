package br.com.hydroom.rpg.fichacontrolador.eventos;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarStatusUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.service.UsuarioAdminService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Canal de eventos — endereço")
class CanalEventosHttpTest extends EventosHttpTestBase {

    @Autowired private Eventos eventos;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private UsuarioAdminService usuarioAdminService;
    @Autowired private CanalEventos canalEventos;

    @Test
    @DisplayName("Dez canais por conta: o décimo primeiro fecha o mais antigo")
    void tetoPorConta() throws Exception {
        Usuario usuario = usuario("Aba em laço");
        Jogo jogo = jogo();
        participa(jogo, usuario, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        List<Canal> canais = new ArrayList<>();
        try {
            for (int i = 0; i < 11; i++) {
                canais.add(abrirCanal(usuario));
            }

            assertThat(canais.getFirst().encerrou()).as("o mais antigo fecha").isTrue();
            new TransactionTemplate(transactionManager)
                    .executeWithoutResult(t -> eventos.jogo(jogo.getId(), "mudou o jogo"));
            for (Canal canal : canais.subList(1, canais.size())) {
                assertThat(canal.proximo()).contains("\"tipo\":\"jogo\"");
            }
        } finally {
            for (Canal canal : canais) {
                canal.close();
            }
        }
    }

    @Test
    @DisplayName("Conta bloqueada: os canais dela fecham depois do commit; os dos outros continuam")
    void contaBloqueadaSaiNaHora() throws Exception {
        Usuario admin = usuario("Admin");
        Usuario bloqueado = usuario("Bloqueado");
        Usuario outro = usuario("Outro");
        Jogo jogo = jogo();
        participa(jogo, outro, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        var bloquear = new AlterarStatusUsuarioRequest(UsuarioStatus.BANIDO, null);
        String cookie = entrar(bloqueado);

        try (Canal celular = abrirCanal(bloqueado); Canal computador = abrirCanal(bloqueado);
             Canal doOutro = abrirCanal(outro)) {
            new TransactionTemplate(transactionManager).executeWithoutResult(t -> {
                usuarioAdminService.alterarStatus(bloqueado.getId(), bloquear, admin.getEmail());
                t.setRollbackOnly();
            });
            assertThat(celular.encerrou(1)).as("bloqueio desfeito não derruba").isFalse();

            usuarioAdminService.alterarStatus(bloqueado.getId(), bloquear, admin.getEmail());

            assertThat(celular.encerrou()).as("celular").isTrue();
            assertThat(computador.encerrou()).as("computador").isTrue();
            assertThat(chamar("/api/v1/eventos", cookie).statusCode()).as("ao reabrir").isEqualTo(401);
            new TransactionTemplate(transactionManager)
                    .executeWithoutResult(t -> eventos.jogo(jogo.getId(), "mudou o jogo"));
            assertThat(doOutro.proximo()).contains("\"tipo\":\"jogo\"");
            assertThat(doOutro.encerrou(1)).as("o outro continua").isFalse();
        }
    }

    @Test
    @DisplayName("Fora há um tempo: só quem não tem canal, e o último caiu antes da folga")
    void foraHa() throws Exception {
        Usuario pessoa = usuario("Tela escondida");
        Duration folga = Duration.ofMinutes(2);
        assertThat(canalEventos.foraHa(pessoa.getEmail(), folga)).as("nunca abriu").isTrue();
        String cookie = entrar(pessoa);

        try (Canal celular = abrirCanal(cookie)) {
            assertThat(canalEventos.foraHa(pessoa.getEmail(), Duration.ZERO)).as("com canal").isFalse();
            sair(cookie);
            assertThat(celular.encerrou()).isTrue();
        }
        long fim = System.currentTimeMillis() + 5_000;
        while (!canalEventos.foraHa(pessoa.getEmail(), Duration.ZERO) && System.currentTimeMillis() < fim) {
            Thread.sleep(50);
        }

        assertThat(canalEventos.foraHa(pessoa.getEmail(), Duration.ZERO)).as("caiu").isTrue();
        assertThat(canalEventos.foraHa(pessoa.getEmail(), folga)).as("caiu agora há pouco").isFalse();
    }

    @Test
    @DisplayName("Sem login, 401")
    void semLogin() throws Exception {
        assertThat(chamar("/api/v1/eventos", null).statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("Com login, abre um fluxo SSE sem cache nem buffer, e o mesmo usuário abre mais de um")
    void abreFluxo() throws Exception {
        Usuario usuario = usuario("Dois aparelhos");

        try (Canal celular = abrirCanal(usuario); Canal computador = abrirCanal(usuario)) {
            var cabecalhos = celular.resposta.headers();
            assertThat(celular.resposta.statusCode()).isEqualTo(200);
            assertThat(cabecalhos.firstValue("Content-Type")).get().asString().startsWith("text/event-stream");
            assertThat(cabecalhos.firstValue("X-Accel-Buffering")).contains("no");
            assertThat(cabecalhos.firstValue("Cache-Control")).contains("no-store");
            assertThat(computador.resposta.statusCode()).isEqualTo(200);
        }
    }

    @Test
    @DisplayName("Com mais canais abertos que conexões no pool, o resto do sistema responde")
    void canalNaoSeguraConexao() throws Exception {
        Usuario usuario = usuario("Mesa cheia");
        String cookie = entrar(usuario);

        try (Canal um = abrirCanal(usuario); Canal dois = abrirCanal(usuario);
             Canal tres = abrirCanal(usuario); Canal quatro = abrirCanal(usuario)) {
            assertThat(chamar("/api/v1/jogos", cookie).statusCode()).isEqualTo(200);
        }
    }

    @Test
    @DisplayName("O navegador pode mandar X-Cliente-Id de outra origem")
    void corsAceitaClienteId() throws Exception {
        HttpResponse<String> preflight = http.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/v1/jogos"))
                        .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                        .header("Origin", "http://localhost:4201")
                        .header("Access-Control-Request-Method", "PUT")
                        .header("Access-Control-Request-Headers", "x-cliente-id")
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(preflight.statusCode()).isEqualTo(200);
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Headers"))
                .get().asString().containsIgnoringCase("x-cliente-id");
    }

    @Test
    @DisplayName("Sair da conta fecha o canal daquele aparelho; o outro aparelho continua")
    void sairFechaSoOCanalDaSessao() throws Exception {
        Usuario pessoa = usuario("Dois aparelhos");
        Jogo jogo = jogo();
        participa(jogo, pessoa, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        String celular = entrar(pessoa);

        try (Canal doCelular = abrirCanal(celular); Canal doComputador = abrirCanal(pessoa)) {
            assertThat(sair(celular)).isEqualTo(200);

            assertThat(doCelular.encerrou()).as("quem saiu").isTrue();
            assertThat(doComputador.encerrou(1)).as("o outro aparelho").isFalse();
            new TransactionTemplate(transactionManager)
                    .executeWithoutResult(t -> eventos.jogo(jogo.getId(), "mudou o jogo"));
            assertThat(doComputador.proximo()).contains("\"tipo\":\"jogo\"");
        }
    }
}
