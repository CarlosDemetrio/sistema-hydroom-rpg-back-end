package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaAjusteRequest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/**
 * Concorrência das ações da sessão. Sem {@code @Transactional}: cada thread tem a sua transação
 * e o que ela confirma é visto pelas outras. O H2 não prova a trava; rodar também em PostgreSQL.
 */
// Grava de verdade (cada thread confirma a sua transação): por isso tem um banco só dela.
// No banco comum, o jogo e as configurações que sobram derrubam as classes seguintes.
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:concorrencia;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Ações da sessão — concorrência")
class FichaAcoesSessaoConcorrenciaTest {

    @Autowired private FichaVidaService fichaVidaService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaAjusteService ajusteService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private FichaVidaRepository fichaVidaRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private FichaCalculationService calculo;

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

    @Test
    @DisplayName("Total que cai no recálculo não engole o dano dado no meio")
    void totalCaiComDano() throws Exception {
        int total = prepararTotal();
        definirVida(total + 3, total + 3);

        duranteORecalculo(-5);

        // O dano espera o recálculo: a vida cai para o total novo e o dano sai inteiro dela.
        assertThat(vidaAtual()).isEqualTo(total - 5);
    }

    @Test
    @DisplayName("Rascunho: total que sobe no recálculo não engole o dano dado no meio")
    void totalSobeEmRascunhoComDano() throws Exception {
        int total = prepararTotal();
        jdbc.update("UPDATE fichas SET status = 'RASCUNHO' WHERE id = ?", ficha.getId());
        definirVida(total - 3, total - 3);

        duranteORecalculo(-5);

        assertThat(vidaAtual()).isEqualTo(total - 5);
    }

    @Test
    @DisplayName("Total que cai no recálculo não engole a cura dada no meio")
    void totalCaiComCura() throws Exception {
        int total = prepararTotal();
        definirVida(5, total + 3);

        duranteORecalculo(100);

        assertThat(vidaAtual()).isEqualTo(total);
    }

    @Test
    @DisplayName("10 ajustes criados ao mesmo tempo entram todos no total")
    void ajustesSimultaneos() throws Exception {
        int total = prepararTotal();

        aoMesmoTempo(10, () -> ajusteService.criar(ficha.getId(), ajusteDeVida(1)));

        assertThat(vidaTotal()).isEqualTo(total + 10);
    }

    @Test
    @DisplayName("Dano dado enquanto um ajuste grava não se perde nem apaga o ajuste")
    void danoDuranteAjuste() throws Exception {
        int total = prepararTotal();
        definirVida(total, total);

        duranteORecalculo(() -> ajusteService.criar(ficha.getId(), ajusteDeVida(-5)), -5);

        assertThat(vidaTotal()).isEqualTo(total - 5);
        assertThat(vidaAtual()).isEqualTo(total - 10);
    }

    private static FichaAjusteRequest ajusteDeVida(int valor) {
        return new FichaAjusteRequest(AlvoEfeito.VIDA, null, valor, "Ajuste", null);
    }

    private int vidaTotal() {
        return jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, ficha.getId());
    }

    /** O total que o recálculo dá a esta ficha. */
    private int prepararTotal() {
        jdbc.update("UPDATE ficha_atributos SET base = 20 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", ficha.getId());
        fichaService.recalcularFicha(ficha.getId());
        return jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, ficha.getId());
    }

    private void definirVida(int atual, int total) {
        jdbc.update("UPDATE ficha_vida SET vida_atual = ?, vida_total = ?, teto = ? WHERE ficha_id = ?",
                atual, total, total, ficha.getId());
    }

    /** Para o recálculo depois de ele ter lido tudo, manda a ação e solta. */
    private void duranteORecalculo(int valor) throws Exception {
        duranteORecalculo(() -> fichaService.recalcularFicha(ficha.getId()), valor);
    }

    private void duranteORecalculo(Runnable gravacao, int valor) throws Exception {
        CountDownLatch leu = new CountDownLatch(1);
        CountDownLatch solta = new CountDownLatch(1);
        doAnswer(chamada -> {
            leu.countDown();
            aguardar(solta);
            return chamada.callRealMethod();
        }).when(calculo).recalcular(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(), any());

        CompletableFuture<Void> recalculo = emOutraThread(gravacao);
        aguardar(leu);
        CompletableFuture<Void> acao = emOutraThread(() -> fichaVidaService.aplicarAcoes(
                ficha.getId(), List.of(dano(UUID.randomUUID().toString(), valor))));
        Thread.sleep(500);
        solta.countDown();
        recalculo.get(30, TimeUnit.SECONDS);
        acao.get(30, TimeUnit.SECONDS);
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
