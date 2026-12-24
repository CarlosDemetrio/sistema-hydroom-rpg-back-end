package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVida;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concorrência das ações da sessão. Sem {@code @Transactional}: cada thread tem a sua transação
 * e o que ela confirma é visto pelas outras. O H2 não prova a trava; rodar também em PostgreSQL.
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Ações da sessão — concorrência")
class FichaAcoesSessaoConcorrenciaTest {

    @Autowired private FichaVidaService fichaVidaService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private FichaVidaRepository fichaVidaRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Jogo jogo;
    private Ficha ficha;

    @BeforeEach
    void setUp() {
        String sufixo = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Concorrência").email(sufixo + "@test.com")
                .provider("google").providerId(sufixo).role("MESTRE").build());
        autenticar();
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Concorrência " + sufixo).build());
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Alvo", null, null, null, null, null, null, false));
        jdbc.update("UPDATE ficha_vida SET vida_atual = 100, vida_total = 100 WHERE ficha_id = ?", ficha.getId());
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("20 danos ao mesmo tempo, com ids diferentes, descontam os 20")
    void danosSimultaneosNaoSePerdem() throws Exception {
        aoMesmoTempo(20, () -> fichaVidaService.aplicarAcoes(ficha.getId(), List.of(dano(UUID.randomUUID().toString(), -1))));

        assertThat(vidaAtual()).isEqualTo(80);
    }

    @Test
    @DisplayName("10 envios simultâneos do mesmo id descontam uma vez e todos recebem o efeito")
    void mesmoIdSimultaneo() throws Exception {
        String id = UUID.randomUUID().toString();

        aoMesmoTempo(10, () -> assertThat(
                fichaVidaService.aplicarAcoes(ficha.getId(), List.of(dano(id, -5))).resultados().getFirst().vida())
                .isEqualTo(-5));

        assertThat(vidaAtual()).isEqualTo(95);
    }

    @Test
    @DisplayName("Recálculo que leu antes de um dano não grava o valor velho por cima")
    void recalculoNaoRegravaVidaAtual() throws Exception {
        CountDownLatch leu = new CountDownLatch(1);
        CountDownLatch danoConfirmado = new CountDownLatch(1);
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        CompletableFuture<Void> recalculo = emOutraThread(() -> tx.executeWithoutResult(status -> {
            FichaVida vida = fichaVidaRepository.findByFichaId(ficha.getId()).orElseThrow();
            leu.countDown();
            aguardar(danoConfirmado);
            vida.setVt(vida.getVt() + 3);
        }));

        aguardar(leu);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 95 WHERE ficha_id = ?", ficha.getId());
        danoConfirmado.countDown();
        recalculo.get(30, TimeUnit.SECONDS);

        assertThat(vidaAtual()).isEqualTo(95);
    }

    private static AcaoSessaoRequest dano(String id, int valor) {
        return new AcaoSessaoRequest(id, TipoAcaoSessao.VIDA, valor, null, null);
    }

    private void aoMesmoTempo(int quantas, Runnable acao) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        List<CompletableFuture<Void>> threads = IntStream.range(0, quantas)
                .mapToObj(i -> emOutraThread(() -> {
                    aguardar(largada);
                    acao.run();
                }))
                .toList();
        largada.countDown();
        for (CompletableFuture<Void> thread : threads) {
            thread.get(60, TimeUnit.SECONDS);
        }
    }

    private int vidaAtual() {
        return jdbc.queryForObject("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", Integer.class, ficha.getId());
    }

    private CompletableFuture<Void> emOutraThread(Runnable acao) {
        CompletableFuture<Void> fim = new CompletableFuture<>();
        Thread.ofPlatform().start(() -> {
            try {
                autenticar();
                acao.run();
                fim.complete(null);
            } catch (Throwable t) {
                fim.completeExceptionally(t);
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
        return fim;
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
    }

    private static void aguardar(CountDownLatch trava) {
        try {
            assertThat(trava.await(30, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
