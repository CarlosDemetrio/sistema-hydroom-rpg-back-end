package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EfeitoAlvo;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Transações de verdade: sem {@code @Transactional} no teste. Para rodar no PostgreSQL, informar
 * {@code COMPANHEIROS_DB_URL} e, pelas variáveis padrão do Spring, o driver, o dialeto e o acesso.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=${COMPANHEIROS_DB_URL:jdbc:h2:mem:companheirocorrida;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000}")
@DisplayName("Companheiros com pedidos ao mesmo tempo")
class CompanheiroConcorrenciaTest {

    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private FichaCondicaoService condicoes;
    @Autowired private CondicaoConfiguracaoService condicaoConfigService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transacoes;

    private Usuario mestre;
    private Jogo jogo;
    private Long dono;
    private Long companheiro;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Corrida " + id).build());
        dono = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Lobo alfa", null, null, null, null, null, null, true)).getId();
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", dono);
        companheiro = fichaService.criarCompanheiro(dono,
                new CriarCompanheiroRequest("Cria", "Lobo", null, null)).getId();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Excluir o dono enquanto duplicam o companheiro espera e leva a cópia junto")
    void excluirEsperaQuemDuplica() throws Exception {
        assertThat(aoLadoDe(this::duplicar, () -> fichaService.excluirNpc(dono))).isNull();

        assertThat(companheirosVivos()).isZero();
    }

    @Test
    @DisplayName("Duplicar enquanto excluem o dono espera e é recusado")
    void duplicarEsperaAExclusao() throws Exception {
        assertThat(aoLadoDe(() -> fichaService.excluirNpc(dono), this::duplicar))
                .isInstanceOf(ResourceNotFoundException.class);

        assertThat(companheirosVivos()).isZero();
    }

    @Test
    @DisplayName("Companheiro de dono já excluído não se duplica")
    void donoExcluidoRecusa() {
        jdbc.update("UPDATE fichas SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", dono);

        assertThatThrownBy(this::duplicar).isInstanceOf(BusinessException.class)
                .hasMessage("O dono deste companheiro foi excluído.");

        assertThat(companheirosVivos()).isEqualTo(1);
    }

    @Test
    @DisplayName("XP ao dono junto com condição em lote nos dois: sem impasse nem perda")
    void xpJuntoDaCondicaoEmLote() throws Exception {
        Long veneno = condicaoConfigService.criar(CondicaoConfig.builder().jogo(jogo).nome("Veneno")
                .cor("#AA0000").duracaoTipo(DuracaoCondicao.ATE_DESCANSAR).acumula(false)
                .efeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.VIDA, null, -1)))).build()).getId();
        long xpAntes = jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, dono);

        try (ExecutorService fila = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 50; i++) {
                Future<?> xp = fila.submit(() -> {
                    autenticar();
                    fichaService.concederXp(dono, new ConcederXpRequest(500L, null));
                });
                Future<?> lote = fila.submit(() -> {
                    autenticar();
                    condicoes.aplicarEmLote(jogo.getId(), new AplicarCondicaoEmLoteRequest(
                            List.of(dono, companheiro), veneno, null, null));
                });
                xp.get(60, TimeUnit.SECONDS);
                lote.get(60, TimeUnit.SECONDS);
            }
        }

        for (Long ficha : List.of(dono, companheiro)) {
            assertThat(jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, ficha))
                    .isEqualTo(xpAntes + 50 * 500);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ficha_condicoes WHERE ficha_id = ?",
                    Long.class, ficha)).isPositive();
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(DISTINCT nivel) FROM fichas WHERE id IN (?, ?)",
                Long.class, dono, companheiro)).isEqualTo(1);
    }

    @Test
    @DisplayName("Dois pedidos juntos não passam do limite: o segundo espera e é recusado")
    void doisPedidosNaoPassamDoLimite() throws Exception {
        regrasJogoService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, 2));

        assertThat(aoLadoDe(() -> criar("Segundo"), () -> criar("Terceiro")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Este personagem já tem o máximo de companheiros (2).");

        assertThat(companheirosVivos()).isEqualTo(2);
    }

    @Test
    @DisplayName("Mudar para XP próprio espera o XP do dono, e o XP do companheiro não se perde")
    void trocaParaXpProprioEsperaOXpDoDono() throws Exception {
        regrasJogoService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, 5));

        assertThat(aoLadoDe(
                () -> fichaService.concederXp(dono, new ConcederXpRequest(50000L, null)),
                () -> regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                        null, null, null, null, null, null, null, null, EvolucaoCompanheiro.XP_PROPRIO, null))))
                .isNull();
        fichaService.concederXp(companheiro, new ConcederXpRequest(700L, null));

        assertThat(jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, companheiro))
                .isEqualTo(50700L);
    }

    private void criar(String nome) {
        fichaService.criarCompanheiro(dono, new CriarCompanheiroRequest(nome, "Lobo", null, null));
    }

    private void duplicar() {
        fichaService.duplicar(companheiro, "Cópia", true);
    }

    private long companheirosVivos() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM fichas WHERE dono_ficha_id = ? AND deleted_at IS NULL",
                Long.class, dono);
    }

    /**
     * Faz {@code primeiro} sem confirmar e dispara {@code segundo}, que tem de ficar esperando.
     * Devolve a recusa do segundo, ou nulo se ele passou depois da espera.
     */
    private Throwable aoLadoDe(Runnable primeiro, Runnable segundo) throws Exception {
        try (ExecutorService fila = Executors.newSingleThreadExecutor()) {
            Future<?> outro = new TransactionTemplate(transacoes).execute(status -> {
                primeiro.run();
                Future<?> disparado = fila.submit(() -> {
                    autenticar();
                    segundo.run();
                });
                assertThatThrownBy(() -> disparado.get(1500, TimeUnit.MILLISECONDS))
                        .as("o segundo pedido não esperou o primeiro")
                        .isInstanceOf(TimeoutException.class);
                return disparado;
            });
            try {
                outro.get(60, TimeUnit.SECONDS);
                return null;
            } catch (ExecutionException e) {
                return e.getCause();
            }
        }
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
