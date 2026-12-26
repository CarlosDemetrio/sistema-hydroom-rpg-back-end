package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

// Grava de verdade: por isso tem um banco só dela
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:renascimento-duplo;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=30000")
@ActiveProfiles("test")
@DisplayName("BE-91 - Dois pedidos juntos não duplicam o requisito")
class RenascimentoDuploCliqueTest {

    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private RenascimentoVantagensService renascimento;
    @MockitoSpyBean private br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository fichasComVantagem;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doisPedidosJuntosNaoDuplicam() throws Exception {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar(mestre);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Duplo " + id).build());
        Long v = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome("Fixa " + id).descricao("Requer 1 Renascimento").formulaCusto("1").nivelMaximo(3)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build()).getId();
        CountDownLatch dois = new CountDownLatch(2);
        doAnswer(chamada -> {
            dois.countDown();
            dois.await(2, TimeUnit.SECONDS);
            return List.of();
        }).when(fichasComVantagem).contarPorVantagem(any(), any());
        var pedido = new br.com.hydroom.rpg.fichacontrolador.dto.request.ExigirRenascimentoRequest(false, List.of(v));
        CompletableFuture<Void> a = emOutraThread(mestre, () -> renascimento.exigir(jogo.getId(), pedido));
        CompletableFuture<Void> b = emOutraThread(mestre, () -> renascimento.exigir(jogo.getId(), pedido));
        a.get(30, TimeUnit.SECONDS);
        b.get(30, TimeUnit.SECONDS);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM vantagem_pre_requisitos WHERE vantagem_id = ?", Integer.class, v))
                .isEqualTo(1);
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
}
