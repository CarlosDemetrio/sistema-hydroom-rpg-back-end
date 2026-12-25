package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.MovimentoCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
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
import org.springframework.test.context.TestPropertySource;

import java.util.ArrayList;
import java.util.List;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.TimeoutException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.DinheiroInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.DinheiroInicialService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.TrocaCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import org.springframework.dao.PessimisticLockingFailureException;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Transações de verdade: sem {@code @Transactional} no teste. Para rodar no PostgreSQL, informar
 * {@code DINHEIRO_DB_URL} e, pelas variáveis padrão do Spring, o driver, o dialeto e o acesso.
 */
@SpringBootTest
@ActiveProfiles("test")
// Banco próprio: o que aqui é gravado de verdade não sobra para as outras classes
@TestPropertySource(properties = "spring.datasource.url=${DINHEIRO_DB_URL:jdbc:h2:mem:carteiracorrida;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE}")
@DisplayName("Carteira com pedidos ao mesmo tempo")
class CarteiraConcorrenciaTest {

    @Autowired private CarteiraService carteiraService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private MoedaConfigRepository moedaRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DinheiroInicialService dinheiroInicialService;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private MoedaConfigService moedaService;
    @Autowired private PlatformTransactionManager transacoes;

    private Usuario mestre;
    private Long ficha;
    private Long moeda;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Moedas " + id).build());
        Long classe = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, classe, null, null, null, false)).getId();
        moeda = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogo.getId()).getFirst().getId();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM ficha_itens");
    }

    @Test
    @DisplayName("Dez pedidos com o mesmo id contam um")
    void mesmoIdContaUmaVez() throws Exception {
        String id = UUID.randomUUID().toString();

        assertThat(aoMesmoTempo(10, i -> () -> movimentar(id, 5))).isEmpty();

        assertThat(saldo()).isEqualTo(5);
        assertThat(linhas()).isEqualTo(1);
    }

    @Test
    @DisplayName("Vinte gastos de 1 sobre 7 moedas: sete valem, o saldo não fica negativo")
    void gastosNaoDeixamNegativo() throws Exception {
        movimentar(UUID.randomUUID().toString(), 7);

        List<Throwable> recusas = aoMesmoTempo(20, i -> () -> movimentar(UUID.randomUUID().toString(), -1));

        assertThat(recusas).hasSize(13).allSatisfy(e -> assertThat(e)
                .hasMessage("Você tem 0 de Bronze e precisa de 1."));
        assertThat(saldo()).isZero();
        assertThat(linhas()).isEqualTo(8);
    }

    @Test
    @DisplayName("Duplicar espera quem está mudando a ficha")
    void duplicarEsperaATravaDaFicha() throws Exception {
        aoLadoDe(() -> fichaRepository.findByIdParaAlterar(ficha).orElseThrow(),
                () -> fichaService.duplicar(ficha, "Cópia", false));
    }

    @Test
    @DisplayName("Excluir a moeda espera quem a está lançando e depois recusa")
    void excluirEsperaOLancamento() throws Exception {
        Long joia = moedaQueSai();

        Throwable recusa = aoLadoDe(() -> movimentar(joia, UUID.randomUUID().toString(), 3),
                () -> moedaService.deletar(joia));

        assertThat(recusa).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Lançar numa moeda que está sendo excluída espera e não grava nela")
    void lancamentoEsperaAExclusao() throws Exception {
        Long joia = moedaQueSai();

        Throwable recusa = aoLadoDe(() -> moedaService.deletar(joia),
                () -> movimentar(joia, UUID.randomUUID().toString(), 3));

        assertThat(recusa).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Oito gravações juntas do dinheiro inicial da mesma classe passam todas")
    void dinheiroInicialJunto() throws Exception {
        Long classe = jdbc.queryForObject("SELECT classe_id FROM fichas WHERE id = ?", Long.class, ficha);
        var pedido = new DinheiroInicialRequest(List.of(new DinheiroInicialRequest.Item(moeda, 5L)));

        assertThat(aoMesmoTempo(8, i -> () -> dinheiroInicialService.trocarDaClasse(classe, pedido))).isEmpty();

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM dinheiro_inicial WHERE classe_id = ?",
                Long.class, classe)).isEqualTo(1);
    }

    @Test
    @DisplayName("Lançar em várias moedas trava em ordem de id, venha o pedido na ordem que vier")
    void lancamentoTravaEmOrdem() throws Exception {
        Long joia = moedaQueSai();
        var itens = List.of(new MovimentoCarteiraRequest.Item(joia, 1L), new MovimentoCarteiraRequest.Item(moeda, 1L));

        assertThat(segurandoAPrimeira(joia, () -> carteiraService.movimentar(ficha,
                new MovimentoCarteiraRequest(UUID.randomUUID().toString(), null, itens), mestre.getId()))).isNull();
    }

    @Test
    @DisplayName("Trocar trava em ordem de id, da maior para a menor também")
    void trocaTravaEmOrdem() throws Exception {
        Long joia = moedaQueSai();
        movimentar(joia, UUID.randomUUID().toString(), 1);

        assertThat(segurandoAPrimeira(joia, () -> carteiraService.trocar(ficha,
                new TrocaCarteiraRequest(UUID.randomUUID().toString(), joia, moeda, 1L), mestre.getId()))).isNull();
    }

    @Test
    @DisplayName("Mudar a configuração de uma moeda espera quem segura outra menor")
    void configuracaoTravaTodasEmOrdem() throws Exception {
        Long joia = moedaQueSai();
        MoedaConfig dados = moedaService.buscarPorId(joia);
        MoedaConfig mudada = MoedaConfig.builder().jogo(dados.getJogo()).nome(dados.getNome()).cor(dados.getCor())
                .ordemExibicao(dados.getOrdemExibicao()).relacao(5L).build();

        assertThat(aoLadoDe(() -> moedaRepository.travarParaLancar(List.of(moeda)),
                () -> moedaService.atualizar(joia, mudada))).isNull();
    }

    @Test
    @DisplayName("Trava esgotada no PostgreSQL chega como choque de trava")
    void travaEsgotada() throws Exception {
        assumeTrue(System.getenv("DINHEIRO_DB_URL") != null);

        Throwable recusa = aoLadoDe(() -> moedaRepository.travarDoJogo(jogoDaFicha()),
                () -> new TransactionTemplate(transacoes).executeWithoutResult(status -> {
                    jdbc.execute("SET LOCAL lock_timeout = '200ms'");
                    movimentar(UUID.randomUUID().toString(), 1);
                }), false);

        assertThat(recusa).isInstanceOf(PessimisticLockingFailureException.class);
    }

    private Long jogoDaFicha() {
        return jdbc.queryForObject("SELECT jogo_id FROM fichas WHERE id = ?", Long.class, ficha);
    }

    /**
     * Uma transação segura a moeda menor, o pedido entra e espera, e só então ela pede a maior. Com
     * travas fora de ordem isso é um impasse. Devolve a recusa do pedido.
     */
    private Throwable segurandoAPrimeira(Long maior, Runnable pedido) throws Exception {
        try (ExecutorService fila = Executors.newSingleThreadExecutor()) {
            Future<?> outro = new TransactionTemplate(transacoes).execute(status -> {
                segurar(moeda);
                Future<?> disparado = fila.submit(() -> {
                    autenticar();
                    pedido.run();
                });
                assertThatThrownBy(() -> disparado.get(500, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
                segurar(maior);
                return disparado;
            });
            return recusaDe(outro);
        }
    }

    private void segurar(Long moedaId) {
        jdbc.queryForObject("SELECT id FROM moedas_config WHERE id = ? FOR UPDATE", Long.class, moedaId);
    }

    private Long moedaQueSai() {
        return jdbc.queryForObject("SELECT m.id FROM moedas_config m JOIN fichas f ON f.jogo_id = m.jogo_id "
                + "WHERE f.id = ? AND m.nome = 'Joia'", Long.class, ficha);
    }

    /**
     * Segura {@code primeiro} sem confirmar e dispara {@code segundo}, que tem de ficar esperando.
     * Devolve a recusa do segundo, ou nulo se ele passou depois da espera.
     */
    private Throwable aoLadoDe(Runnable primeiro, Runnable segundo) throws Exception {
        return aoLadoDe(primeiro, segundo, true);
    }

    private Throwable aoLadoDe(Runnable primeiro, Runnable segundo, boolean temDeEsperar) throws Exception {
        try (ExecutorService fila = Executors.newSingleThreadExecutor()) {
            Future<?> outro = new TransactionTemplate(transacoes).execute(status -> {
                primeiro.run();
                Future<?> disparado = fila.submit(() -> {
                    autenticar();
                    segundo.run();
                });
                if (temDeEsperar) {
                    assertThatThrownBy(() -> disparado.get(1500, TimeUnit.MILLISECONDS))
                            .as("o segundo pedido não esperou o primeiro")
                            .isInstanceOf(TimeoutException.class);
                } else {
                    recusaDe(disparado);
                }
                return disparado;
            });
            return recusaDe(outro);
        }
    }

    private static Throwable recusaDe(Future<?> pedido) {
        try {
            pedido.get(60, TimeUnit.SECONDS);
            return null;
        } catch (ExecutionException e) {
            return e.getCause();
        } catch (InterruptedException | TimeoutException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Throwable> aoMesmoTempo(int quantos, IntFunction<Runnable> pedido) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        List<Throwable> falhas = new ArrayList<>();
        try (ExecutorService fila = Executors.newFixedThreadPool(quantos)) {
            List<Future<?>> pedidos = new ArrayList<>();
            for (int i = 0; i < quantos; i++) {
                Runnable acao = pedido.apply(i);
                pedidos.add(fila.submit(() -> {
                    autenticar();
                    largada.await();
                    acao.run();
                    return null;
                }));
            }
            largada.countDown();
            for (Future<?> feito : pedidos) {
                try {
                    feito.get(60, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    falhas.add(e.getCause());
                }
            }
        }
        return falhas;
    }

    private void movimentar(String id, long valor) {
        movimentar(moeda, id, valor);
    }

    private void movimentar(Long moeda, String id, long valor) {
        carteiraService.movimentar(ficha, new MovimentoCarteiraRequest(id, null,
                List.of(new MovimentoCarteiraRequest.Item(moeda, valor))), mestre.getId());
    }

    private long saldo() {
        return jdbc.queryForObject("SELECT quantidade FROM ficha_moedas WHERE ficha_id = ? AND moeda_id = ?",
                Long.class, ficha, moeda);
    }

    private long linhas() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM ficha_moeda_movimentos WHERE ficha_id = ?",
                Long.class, ficha);
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
