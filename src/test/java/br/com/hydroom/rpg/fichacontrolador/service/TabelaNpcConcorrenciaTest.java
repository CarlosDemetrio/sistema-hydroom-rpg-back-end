package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarTabelaNpcRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.CelulaNpc;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Duas gravações da tabela de NPC ao mesmo tempo. Sem {@code @Transactional}: cada thread tem a sua
 * transação. O H2 não prova a trava; rodar também em PostgreSQL.
 */
// Grava de verdade: por isso tem um banco só dela
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:tabela-npc-concorrencia;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=30000")
@ActiveProfiles("test")
@DisplayName("Tabela de NPC: gravações ao mesmo tempo")
class TabelaNpcConcorrenciaTest {

    @Autowired private TabelaNpcService service;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PlatformTransactionManager transactionManager;

    private Usuario mestre;
    private Jogo jogo;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Tabela " + id).build());
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("A segunda gravação não apaga a célula que a primeira acabou de gravar")
    void celulasDiferentes() throws Exception {
        salvar(1);

        aoMesmoTempo(2, 3);

        assertThat(niveisGuardados()).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("Num jogo sem regras gravadas, as duas primeiras gravações também ficam")
    void primeiraGravacao() throws Exception {
        aoMesmoTempo(2, 3);

        assertThat(niveisGuardados()).containsExactly(2, 3);
    }

    /** A primeira grava e segura a transação; a segunda chega no meio. */
    private void aoMesmoTempo(int primeira, int segunda) throws Exception {
        var gravou = new CountDownLatch(1);
        var solta = new CountDownLatch(1);
        var a = fio(() -> new TransactionTemplate(transactionManager).executeWithoutResult(t -> {
            salvar(primeira);
            gravou.countDown();
            aguardar(solta);
        }));
        aguardar(gravou);
        var b = fio(() -> salvar(segunda));
        Thread.sleep(1500);
        solta.countDown();
        a.get(60, TimeUnit.SECONDS);
        b.get(60, TimeUnit.SECONDS);
    }

    private static void aguardar(CountDownLatch sinal) {
        try {
            assertThat(sinal.await(30, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private CompletableFuture<Void> fio(Runnable tarefa) {
        return CompletableFuture.runAsync(() -> {
            autenticar();
            tarefa.run();
        }, r -> Thread.ofPlatform().start(r));
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
    }

    private void salvar(int nivel) {
        service.salvar(jogo.getId(),
                new AtualizarTabelaNpcRequest(List.of(new CelulaNpc(0, 0, nivel, 500, null)), false));
    }

    private List<Integer> niveisGuardados() {
        return service.exportar(jogo.getId()).stream().map(CelulaNpc::nivel).toList();
    }
}
