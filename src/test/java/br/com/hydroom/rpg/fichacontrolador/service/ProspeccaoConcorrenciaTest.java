package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.GanharComVinteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UsarProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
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
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concorrência das prospecções. Sem {@code @Transactional}. O H2 não prova a trava; rodar também em
 * PostgreSQL com SPRING_DATASOURCE_URL apontando para um banco descartável.
 */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:prospeccao-concorrencia;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Prospecção — concorrência")
class ProspeccaoConcorrenciaTest {

    private static final int VEZES = 50;

    @Autowired private ProspeccaoService service;
    @Autowired private SessaoDoJogoService sessaoService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private DadoProspeccaoConfigRepository dadoRepository;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Jogo jogo;
    private Long d4;

    @BeforeEach
    void setUp() {
        String sufixo = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Concorrência").email(sufixo + "@test.com")
                .provider("google").providerId(sufixo).role("MESTRE").build());
        autenticar();
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Concorrência " + sufixo).build());
        d4 = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(d -> d.getNumeroFaces() == 4).findFirst().orElseThrow().getId();
    }

    @Test
    @DisplayName("1 dado e dois usos juntos: um passa")
    void doisUsos() {
        for (int i = 0; i < VEZES; i++) {
            Long ficha = ficha();
            service.conceder(ficha, new ConcederProspeccaoRequest(d4, 1));
            assertThat(juntos(() -> service.usar(ficha, new UsarProspeccaoRequest(d4)))).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT quantidade FROM ficha_prospeccao WHERE ficha_id = ? "
                    + "AND dado_prospeccao_config_id = ?", Integer.class, ficha, d4)).isZero();
        }
    }

    @Test
    @DisplayName("Faltando 1 para o máximo, dois 20 juntos: um passa")
    void doisVintes() {
        for (int i = 0; i < VEZES; i++) {
            Long ficha = ficha();
            for (int n = 0; n < 3; n++) {
                vinte(ficha);
            }
            assertThat(juntos(() -> vinte(ficha))).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Dois encerramentos juntos gravam um")
    void doisEncerramentos() {
        for (int i = 0; i < VEZES; i++) {
            long atual = sessaoService.buscar(jogo.getId()).atual();
            juntos(() -> sessaoService.encerrar(jogo.getId(), atual));
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sessoes_encerradas WHERE jogo_id = ?",
                    Integer.class, jogo.getId())).isEqualTo(i + 1);
        }
    }

    private Long ficha() {
        Long id = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Alvo " + UUID.randomUUID(), null, null, null, null, null, null, false)).getId();
        jdbc.update("UPDATE fichas SET renascimentos = 1, status = 'ATIVA' WHERE id = ?", id);
        return id;
    }

    private void vinte(Long ficha) {
        service.ganharComVinte(ficha, new GanharComVinteRequest(UUID.randomUUID().toString()));
    }

    /** @return quantas das duas chamadas passaram */
    private int juntos(Runnable tarefa) {
        CountDownLatch largada = new CountDownLatch(1);
        List<CompletableFuture<Boolean>> execucoes = IntStream.range(0, 2)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    autenticar();
                    try {
                        largada.await(30, TimeUnit.SECONDS);
                        tarefa.run();
                        return true;
                    } catch (br.com.hydroom.rpg.fichacontrolador.exception.BusinessException | br.com.hydroom.rpg.fichacontrolador.exception.ValidationException recusa) {
                        return false;
                    } catch (InterruptedException e) {
                        throw new IllegalStateException(e);
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }, comando -> new Thread(comando).start()))
                .toList();
        largada.countDown();
        return (int) execucoes.stream().map(CompletableFuture::join).filter(Boolean::booleanValue).count();
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
