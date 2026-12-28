package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dois pedidos ao mesmo tempo na mesma ficha. O H2 não prova a trava: para PostgreSQL, rodar com
 * TESTE_PG_URL, TESTE_PG_DRIVER, TESTE_PG_DIALETO, TESTE_PG_USUARIO e TESTE_PG_SENHA.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${TESTE_PG_URL:jdbc:h2:mem:renascer-concorrencia;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE}",
        "spring.datasource.driver-class-name=${TESTE_PG_DRIVER:org.h2.Driver}",
        "spring.jpa.properties.hibernate.dialect=${TESTE_PG_DIALETO:org.hibernate.dialect.H2Dialect}",
        "spring.datasource.username=${TESTE_PG_USUARIO:sa}",
        "spring.datasource.password=${TESTE_PG_SENHA:}"})
@ActiveProfiles("test")
@DisplayName("Renascer — pedidos ao mesmo tempo")
class RenascimentoConcorrenciaTest {

    @Autowired private FichaService fichaService;
    @Autowired private RenascimentoService renascimentoService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Long fichaId;
    private Long jogoId;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@teste.local").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        jogoId = jogoService.criarJogo(CriarJogoRequest.builder().nome("Subida " + id).build()).getId();
    }

    @Test
    @DisplayName("O mesmo renascimento pedido duas vezes ao mesmo tempo, 50 vezes, vale uma")
    void mesmoPedidoDuasVezes() throws Exception {
        for (int i = 0; i < 50; i++) {
            prontaPara();
            AtomicInteger conflitos = new AtomicInteger();
            Runnable pedido = () -> {
                try {
                    renascimentoService.renascer(fichaId, new RenascerRequest(
                            TipoRenascimento.RENASCIMENTO, 1, null, null, null, null, null, null));
                } catch (ConflictException e) {
                    conflitos.incrementAndGet();
                }
            };
            aoMesmoTempo(pedido, pedido);

            assertThat(conflitos).hasValue(1);
            assertThat(jdbc.queryForMap("SELECT renascimentos, nivel, xp, pontos_vantagem_guardados FROM fichas "
                    + "WHERE id = ?", fichaId).values()).containsExactly(1, 1, 0L, 87);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM ficha_renascimentos WHERE ficha_id = ? "
                    + "AND desfeito_em IS NULL", Integer.class, fichaId)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Renascer junto com dar XP não perde nem um nem outro")
    void renascerEDarXp() throws Exception {
        for (int i = 0; i < 20; i++) {
            prontaPara();
            aoMesmoTempo(
                    () -> renascimentoService.renascer(fichaId, new RenascerRequest(
                            TipoRenascimento.RENASCIMENTO, 1, null, null, null, null, null, null)),
                    () -> fichaService.concederXp(fichaId, new ConcederXpRequest(500L, null)));

            long xp = jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, fichaId);
            long guardado = jdbc.queryForObject("SELECT xp_antes FROM ficha_renascimentos WHERE ficha_id = ? "
                    + "ORDER BY id DESC LIMIT 1", Long.class, fichaId);
            assertThat(xp + guardado).isEqualTo(640_500L);
            assertThat(jdbc.queryForObject("SELECT renascimentos FROM fichas WHERE id = ?", Integer.class, fichaId))
                    .isEqualTo(1);
        }
    }

    private void prontaPara() {
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogoId, "Alvo", mestre.getId(), null, null, null, null, null, false)).getId();
        jdbc.update("UPDATE fichas SET status = 'ATIVA', nivel = 35, xp = 640000 WHERE id = ?", fichaId);
        fichaService.recalcularFicha(fichaId);
    }

    private void aoMesmoTempo(Runnable um, Runnable outro) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        CompletableFuture<?>[] tarefas = List.of(um, outro).stream().map(tarefa -> CompletableFuture.runAsync(() -> {
            autenticar();
            try {
                largada.await();
                tarefa.run();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        })).toArray(CompletableFuture[]::new);
        largada.countDown();
        CompletableFuture.allOf(tarefas).get(60, TimeUnit.SECONDS);
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
    }
}
