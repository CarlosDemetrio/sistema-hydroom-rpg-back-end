package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AvancarRodadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EfeitoAlvo;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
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
import java.util.Map;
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
 * {@code CONDICOES_DB_URL} e, pelas variáveis padrão do Spring, o driver, o dialeto e o acesso.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=${CONDICOES_DB_URL:jdbc:h2:mem:condicaocorrida;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000}")
@DisplayName("Condições com pedidos ao mesmo tempo")
class FichaCondicaoConcorrenciaTest {

    @Autowired private FichaCondicaoService condicoes;
    @Autowired private CondicaoConfiguracaoService configService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transacoes;

    private Usuario mestre;
    private Jogo jogo;
    private Long vigor;
    private Long ficha;
    private CondicaoConfig veneno;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Corrida " + id).build());
        vigor = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow().getId();
        ficha = novaFicha("Herói");
        veneno = condicao("Veneno", 3, new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor, -5));
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("O lote espera a edição da condição e aplica o valor novo")
    void loteEsperaAEdicao() throws Exception {
        int antes = vigorDe(ficha);

        assertThat(aoLadoDe(() -> editar(veneno, -2), () -> emLote(veneno))).isNull();

        assertThat(vigorDe(ficha)).isEqualTo(antes - 2);
    }

    @Test
    @DisplayName("O lote espera desligarem a parte e é recusado")
    void loteEsperaODesligamento() throws Exception {
        int antes = vigorDe(ficha);

        Throwable recusa = aoLadoDe(this::desligar, () -> emLote(veneno));

        assertThat(recusa).hasMessage(ParteDoJogo.CONDICOES.getRecusa());
        assertThat(vigorDe(ficha)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Avançar a rodada espera desligarem a parte e é recusado")
    void rodadaEsperaODesligamento() throws Exception {
        int antes = vigorDe(ficha);
        emLote(veneno);
        emLote(condicao("Curto", 1, new EfeitoAlvo(AlvoEfeito.VIDA, null, -1)));

        Throwable recusa = aoLadoDe(this::desligar, () -> condicoes.avancarRodada(jogo.getId(),
                new AvancarRodadaRequest(UUID.randomUUID().toString(), List.of(ficha))));

        assertThat(recusa).hasMessage(ParteDoJogo.CONDICOES.getRecusa());
        assertThat(vigorDe(ficha)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Excluir a condição espera quem a está aplicando e depois recusa")
    void excluirEsperaQuemAplica() throws Exception {
        Throwable recusa = aoLadoDe(() -> aplicar(ficha), () -> configService.deletar(veneno.getId()));

        assertThat(recusa).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Aplicar e aplicar em lote esperam a exclusão e não gravam a condição excluída")
    void aplicarEsperaAExclusao() throws Exception {
        CondicaoConfig outra = condicao("Outra", 3, new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor, -1));
        int antes = vigorDe(ficha);

        assertThat(aoLadoDe(() -> configService.deletar(veneno.getId()), () -> aplicar(ficha)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(aoLadoDe(() -> configService.deletar(outra.getId()), () -> emLote(outra)))
                .isInstanceOf(ResourceNotFoundException.class);

        assertThat(vigorDe(ficha)).isEqualTo(antes);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ficha_condicoes WHERE ficha_id = ?",
                Long.class, ficha)).isZero();
    }

    @Test
    @DisplayName("Editar a condição enquanto a aplicam não gera impasse e vale o valor novo")
    void editarJuntoDeQuemAplica() throws Exception {
        Long segunda = novaFicha("Segundo");
        int antes = vigorDe(segunda);

        // Quem aplica já tem a segunda ficha quando a edição chega, e só então pede a condição
        try (ExecutorService fila = Executors.newSingleThreadExecutor()) {
            Future<?> edicao = new TransactionTemplate(transacoes).execute(status -> {
                jdbc.queryForObject("SELECT id FROM fichas WHERE id = ? FOR UPDATE", Long.class, segunda);
                Future<?> disparada = disparar(fila, () -> editar(veneno, -2));
                aplicar(segunda);
                return disparada;
            });
            assertThat(recusaDe(edicao)).isNull();
        }

        assertThat(vigorDe(segunda)).isEqualTo(antes - 2);
    }

    private void aplicar(Long fichaId) {
        condicoes.aplicar(fichaId, new AplicarCondicaoRequest(veneno.getId(), null, null));
    }

    private Long novaFicha(String nome) {
        Long id = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), nome, mestre.getId(), null, null, null, null, null, false)).getId();
        jdbc.update("UPDATE ficha_atributos SET base = 15 WHERE ficha_id = ?", id);
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", id);
        fichaService.recalcularFicha(id);
        return id;
    }

    private CondicaoConfig condicao(String nome, int rodadas, EfeitoAlvo efeito) {
        return configService.criar(CondicaoConfig.builder().jogo(jogo).nome(nome).cor("#AA0000")
                .duracaoTipo(DuracaoCondicao.RODADAS).duracaoRodadas(rodadas)
                .efeitos(new ArrayList<>(List.of(efeito))).build());
    }

    private void editar(CondicaoConfig c, int valor) {
        // Com o nome junto, a edição grava também a linha da condição, não só os efeitos
        configService.atualizar(c.getId(), CondicaoConfig.builder().id(c.getId()).jogo(jogo).nome(c.getNome() + " II")
                .cor(c.getCor()).duracaoTipo(c.getDuracaoTipo()).duracaoRodadas(c.getDuracaoRodadas())
                .ordemExibicao(c.getOrdemExibicao())
                .efeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor, valor)))).build());
    }

    private void emLote(CondicaoConfig c) {
        condicoes.aplicarEmLote(jogo.getId(),
                new AplicarCondicaoEmLoteRequest(List.of(ficha), c.getId(), null, null));
    }

    private void desligar() {
        regrasJogoService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.CONDICOES, false), null));
    }

    private int vigorDe(Long fichaId) {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, vigor);
    }

    /**
     * Faz {@code primeiro} sem confirmar e dispara {@code segundo}, que tem de ficar esperando.
     * Devolve a recusa do segundo, ou nulo se ele passou depois da espera.
     */
    private Throwable aoLadoDe(Runnable primeiro, Runnable segundo) throws Exception {
        try (ExecutorService fila = Executors.newSingleThreadExecutor()) {
            Future<?> outro = new TransactionTemplate(transacoes).execute(status -> {
                primeiro.run();
                Future<?> disparado = disparar(fila, segundo);
                return disparado;
            });
            return recusaDe(outro);
        }
    }

    private Future<?> disparar(ExecutorService fila, Runnable pedido) {
        Future<?> disparado = fila.submit(() -> {
            autenticar();
            pedido.run();
        });
        assertThatThrownBy(() -> disparado.get(1500, TimeUnit.MILLISECONDS))
                .as("o segundo pedido não esperou o primeiro")
                .isInstanceOf(TimeoutException.class);
        return disparado;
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

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
