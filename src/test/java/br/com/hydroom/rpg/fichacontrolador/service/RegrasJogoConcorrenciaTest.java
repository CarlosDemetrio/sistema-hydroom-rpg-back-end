package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

// Grava de verdade: por isso tem um banco só dela
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:regras-concorrencia;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=30000")
@ActiveProfiles("test")
@DisplayName("BE-153 - Duas trocas de regras no mesmo instante")
class RegrasJogoConcorrenciaTest {

    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private UsuarioRepository usuarioRepository;
    @MockitoSpyBean private Eventos eventos;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("cada pedido muda um campo, e as duas escolhas ficam")
    void asDuasEscolhasFicam() throws Exception {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar(mestre);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Regras " + id).build());
        // A linha das regras já existe: a disputa é na troca, não na criação
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null,
                null, null, null, null, 6));

        CountDownLatch gravando = new CountDownLatch(1);
        CountDownLatch solta = new CountDownLatch(1);
        AtomicBoolean primeira = new AtomicBoolean(true);
        // Para a primeira no meio: já leu e já gravou, ainda sem o commit
        doAnswer(chamada -> {
            chamada.callRealMethod();
            if (primeira.getAndSet(false)) {
                gravando.countDown();
                aguardar(solta);
            }
            return null;
        }).when(eventos).regras(any());

        CompletableFuture<Void> soma = emOutraThread(mestre, () -> regrasService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, false, null, null, null)));
        aguardar(gravando);
        CompletableFuture<Void> cura = emOutraThread(mestre, () -> regrasService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, false, null, null)));
        Thread.sleep(500);
        solta.countDown();
        soma.get(30, TimeUnit.SECONDS);
        cura.get(30, TimeUnit.SECONDS);

        autenticar(mestre);
        var regras = regrasService.buscar(jogo.getId());
        assertThat(regras.jogadorSomaDinheiro()).as("escolha do primeiro pedido").isFalse();
        assertThat(regras.jogadorCuraTudo()).as("escolha do segundo pedido").isFalse();
    }

    private CompletableFuture<Void> emOutraThread(Usuario quem, Runnable acao) {
        CompletableFuture<Void> fim = new CompletableFuture<>();
        Thread.ofPlatform().start(() -> {
            try {
                autenticar(quem);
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

    private void autenticar(Usuario quem) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(quem.getEmail(), null, List.of()));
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
