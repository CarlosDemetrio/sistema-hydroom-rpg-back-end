package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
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
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:ultimomestre;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000")
@DisplayName("BE-86: dois Mestres saindo juntos")
class UltimoMestreConcorrenciaTest {

    @Autowired private JogoParticipanteService participanteService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private PlatformTransactionManager transacoes;

    @Test
    @DisplayName("O segundo espera o primeiro terminar e é recusado")
    void naoFicaSemMestre() throws Exception {
        Usuario um = mestre();
        Usuario dois = mestre();
        autenticar(um);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Corrida " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(dois).role(RoleJogo.MESTRE).build());
        Long linhaUm = linha(jogo, um);
        Long linhaDois = linha(jogo, dois);

        try (var outra = Executors.newSingleThreadExecutor()) {
            Future<?>[] segundo = new Future<?>[1];
            new TransactionTemplate(transacoes).executeWithoutResult(t -> {
                participanteService.remover(jogo.getId(), linhaUm);
                segundo[0] = outra.submit(() -> {
                    autenticar(dois);
                    participanteService.remover(jogo.getId(), linhaDois);
                });
                // Dá tempo de o segundo passar, se nada o segurar, antes de o primeiro confirmar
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
        assertThat(participanteRepository.findByJogoIdAndRole(jogo.getId(), RoleJogo.MESTRE))
                .extracting(JogoParticipante::getId).containsExactly(linhaDois);
    }

    private Usuario mestre() {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
    }

    private Long linha(Jogo jogo, Usuario usuario) {
        return participanteRepository
                .findByJogoIdAndUsuarioIdAndRole(jogo.getId(), usuario.getId(), RoleJogo.MESTRE).orElseThrow().getId();
    }

    private static void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }
}
