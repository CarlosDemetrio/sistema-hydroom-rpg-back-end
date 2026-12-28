package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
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
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:custo-concorrencia;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=30000")
@ActiveProfiles("test")
@DisplayName("BE-56 - Trocar o modo de custo no meio de uma compra")
class CustoDeVantagemConcorrenciaTest {

    @Autowired private FichaVantagemService vantagemService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private PontosFichaService pontos;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("a troca espera a compra aberta terminar, e a compra vale inteira no modo antigo")
    void trocaEsperaACompra() throws Exception {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar(mestre);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Custo " + id).build());
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, ModoCustoVantagem.TOTAL));
        VantagemConfig vantagem = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome("Fixa " + id).formulaCusto("nivel_vantagem").nivelMaximo(3)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
        Long ficha = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", null, null, null,
                null, null, null, false)).getId();
        Long linha = vantagemService.comprar(ficha, vantagem.getId()).getId();

        CountDownLatch comprando = new CountDownLatch(1);
        CountDownLatch solta = new CountDownLatch(1);
        // Para a subida no meio: já travou a ficha e ainda vai conferir o saldo
        doAnswer(chamada -> {
            comprando.countDown();
            aguardar(solta);
            return chamada.callRealMethod();
        }).when(pontos).calcularTotais(any());

        CompletableFuture<Void> subida = emOutraThread(mestre, () -> vantagemService.aumentarNivel(ficha, linha));
        aguardar(comprando);
        CompletableFuture<Void> troca = emOutraThread(mestre, () -> regrasService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(null, null, ModoCustoVantagem.POR_NIVEL)));
        Thread.sleep(500);
        boolean esperou = !troca.isDone();
        solta.countDown();
        subida.get(30, TimeUnit.SECONDS);
        troca.get(30, TimeUnit.SECONDS);

        assertThat(esperou).as("a troca esperou a subida").isTrue();
        // No modo antigo paga 2 ao todo; no novo seriam 1 + 2
        assertThat(jdbc.queryForObject("SELECT custo_pago FROM ficha_vantagens WHERE id = ?", Integer.class, linha))
                .isEqualTo(2);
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
