package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FaixasCargaRequest;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Item entrando na ficha enquanto outra gravação está em curso. Sem {@code @Transactional}: cada
 * thread tem a sua transação. O H2 não prova a trava; rodar também em PostgreSQL.
 */
// Grava de verdade: por isso tem um banco só dela
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:peso-concorrencia;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=30000")
@ActiveProfiles("test")
@DisplayName("Excesso de peso: gravações ao mesmo tempo")
class ExcessoDePesoConcorrenciaTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private CargaService cargaService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Jogo jogo;
    private Long fichaId;
    private Long agilidade;
    private Long raridade;
    private BigDecimal limite;
    private int cheia;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Peso " + id).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Carregador", null, null, null, null, null, null, false)).getId();
        agilidade = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "AGI".equals(a.getAbreviacao())).findFirst().orElseThrow().getId();
        raridade = raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        fichaService.recalcularFicha(fichaId);
        limite = cargaService.limite(fichaId);
        assertThat(limite).isPositive();
        cheia = total();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Dez itens ao mesmo tempo somam o peso dos dez")
    void dezItens() throws Exception {
        BigDecimal parte = limite.multiply(new BigDecimal("0.16"));

        List<CompletableFuture<Void>> fios = IntStream.range(0, 10).mapToObj(i -> fio(() -> dar(parte))).toList();
        for (var f : fios) {
            f.get(60, TimeUnit.SECONDS);
        }

        assertThat(total()).isEqualTo(cheia - 5);
    }

    @Test
    @DisplayName("Item que entra enquanto as faixas saem não fica penalizado")
    void faixasRetiradas() throws Exception {
        primeiroSegura(() -> salvar(), () -> dar(limite.add(BigDecimal.ONE)));

        assertThat(total()).isEqualTo(cheia);
    }

    @Test
    @DisplayName("Faixa criada enquanto o item entra pega o item")
    void faixasCriadas() throws Exception {
        salvar();

        primeiroSegura(() -> dar(limite.add(BigDecimal.ONE)),
                () -> salvar(new FaixasCargaRequest.Faixa(100,
                        List.of(new FaixasCargaRequest.Penalidade(AlvoEfeito.ATRIBUTO, agilidade, 2)))));

        assertThat(total()).isEqualTo(cheia - 2);
    }

    /** O primeiro grava e segura a transação; o segundo chega no meio. */
    private void primeiroSegura(Runnable primeiro, Runnable segundo) throws Exception {
        var gravou = new CountDownLatch(1);
        var solta = new CountDownLatch(1);
        var a = fio(() -> new TransactionTemplate(transactionManager).executeWithoutResult(t -> {
            primeiro.run();
            gravou.countDown();
            aguardar(solta);
        }));
        aguardar(gravou);
        var b = fio(segundo);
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

    private void dar(BigDecimal peso) {
        itemService.adicionarItemCustomizado(fichaId,
                new FichaItemCustomizadoRequest("Pedra", raridade, peso, 1, null), mestre.getId());
    }

    private void salvar(FaixasCargaRequest.Faixa... faixas) {
        regrasService.salvarFaixasDeCarga(jogo.getId(), new FaixasCargaRequest(List.of(faixas)));
    }

    private int total() {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, agilidade);
    }
}
