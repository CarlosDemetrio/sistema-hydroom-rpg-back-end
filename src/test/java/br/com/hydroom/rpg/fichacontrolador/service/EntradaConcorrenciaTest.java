package br.com.hydroom.rpg.fichacontrolador.service;

import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.ParameterizedTest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

/** Transações de verdade: sem {@code @Transactional} no teste, em banco próprio. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:entradadireta;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000")
@DisplayName("BE-95: dois toques em Entrar")
class EntradaConcorrenciaTest {

    @Autowired private JogoParticipanteService participanteService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private PlatformTransactionManager transacoes;

    @Test
    @DisplayName("O segundo toque espera o primeiro e não cria outra linha")
    void umaLinhaSo() throws Exception {
        Usuario dono = mestre();
        Usuario quem = mestre();
        autenticar(dono);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Toques " + UUID.randomUUID()).build());

        try (var outro = Executors.newSingleThreadExecutor()) {
            Future<?>[] segundo = new Future<?>[1];
            new TransactionTemplate(transacoes).executeWithoutResult(t -> {
                autenticar(quem);
                participanteService.solicitar(jogo.getId());
                segundo[0] = outro.submit(() -> {
                    autenticar(quem);
                    participanteService.solicitar(jogo.getId());
                });
                try {
                    segundo[0].get(1, TimeUnit.SECONDS);
                } catch (TimeoutException esperado) {
                    // está esperando a trava
                } catch (InterruptedException | ExecutionException e) {
                    throw new IllegalStateException(e);
                }
            });

            Throwable recusa = null;
            try {
                segundo[0].get(15, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                recusa = e.getCause();
            }
            assertThat(recusa).isInstanceOf(ConflictException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
        assertThat(participanteRepository.findByJogoIdAndUsuarioIdAndRole(jogo.getId(), quem.getId(), RoleJogo.JOGADOR))
                .isPresent();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"aprovar", "rejeitar", "cancelar"})
    @DisplayName("Pedido atrasado espera e não passa por cima do banimento")
    void banimentoNaoSePerde(String atrasado) throws Exception {
        Usuario dono = mestre();
        Usuario quem = mestre();
        autenticar(dono);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Banir " + UUID.randomUUID()).build());
        Long linha = participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(quem)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.PENDENTE).build()).getId();

        try (var outro = Executors.newSingleThreadExecutor()) {
            Future<?>[] segundo = new Future<?>[1];
            new TransactionTemplate(transacoes).executeWithoutResult(t -> {
                autenticar(quem);
                participanteService.solicitar(jogo.getId());
                autenticar(dono);
                participanteService.banir(jogo.getId(), linha);
                segundo[0] = outro.submit(() -> {
                    switch (atrasado) {
                        case "aprovar" -> {
                            autenticar(dono);
                            participanteService.aprovar(jogo.getId(), linha);
                        }
                        case "rejeitar" -> {
                            autenticar(dono);
                            participanteService.rejeitar(jogo.getId(), linha);
                        }
                        default -> {
                            autenticar(quem);
                            participanteService.cancelarSolicitacao(jogo.getId());
                        }
                    }
                });
                try {
                    segundo[0].get(1, TimeUnit.SECONDS);
                } catch (TimeoutException esperado) {
                    // está esperando a trava
                } catch (InterruptedException | ExecutionException e) {
                    throw new IllegalStateException(e);
                }
            });
            try {
                segundo[0].get(15, TimeUnit.SECONDS);
            } catch (ExecutionException recusado) {
                // o atrasado é recusado
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
        JogoParticipante fim = participanteRepository
                .findJogadorIncluindoRemovidos(jogo.getId(), quem.getId()).orElseThrow();
        assertThat(fim.getStatus()).isEqualTo(StatusParticipante.BANIDO);
        assertThat(fim.isActive()).isTrue();
    }

    private Usuario mestre() {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
    }

    private static void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }
}
