package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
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

// Grava de verdade (cada thread confirma a sua transação): por isso tem um banco só dela.
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:aparencia-concorrencia;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Aparência — concluir e gravar ao mesmo tempo")
class FichaAparenciaConcorrenciaTest {

    @Autowired private FichaAparenciaService aparenciaService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private KitInicialFichaService kitService;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private GeneroConfigRepository generoRepository;
    @Autowired private IndoleConfigRepository indoleRepository;
    @Autowired private PresencaConfigRepository presencaRepository;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private PontosFichaService pontos;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("com a conclusão aberta, a gravação do jogador espera e depois é recusada")
    void gravarEsperaConcluir() throws Exception {
        Usuario mestre = usuario("MESTRE");
        Usuario jogador = usuario("JOGADOR");
        autenticar(mestre);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Concorrência " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        var humano = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        Long ficha = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", jogador.getId(), humano.getId(),
                // Há classes do padrão que são só de uma raça: vai a primeira que serve a qualquer uma
                classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                        .filter(c -> c.getRacaIds().isEmpty()).findFirst().orElseThrow().getId(),
                generoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                indoleRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                presencaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(), false)).getId();
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        autenticar(jogador);
        aparenciaService.salvar(ficha, altura(170));

        CountDownLatch conferiu = new CountDownLatch(1);
        CountDownLatch solta = new CountDownLatch(1);
        // Para a conclusão depois de ela ter conferido a aparência
        doAnswer(chamada -> {
            conferiu.countDown();
            aguardar(solta);
            return chamada.callRealMethod();
        }).when(pontos).calcularTotais(any());

        CompletableFuture<Void> conclusao = emOutraThread(jogador, () -> fichaService.completar(ficha));
        aguardar(conferiu);
        CompletableFuture<Void> gravacao = emOutraThread(jogador,
                () -> aparenciaService.salvar(ficha, altura(300)));
        Thread.sleep(500);
        boolean esperou = !gravacao.isDone();
        solta.countDown();
        conclusao.get(30, TimeUnit.SECONDS);
        Throwable recusa = gravacao.handle((ok, erro) -> erro).get(30, TimeUnit.SECONDS);

        assertThat(esperou).as("a gravação esperou a conclusão").isTrue();
        assertThat(recusa).isInstanceOf(CampoForaDaRegraException.class);
        assertThat(jdbc.queryForObject("SELECT status FROM fichas WHERE id = ?", String.class, ficha))
                .isEqualTo("ATIVA");
        assertThat(jdbc.queryForObject("SELECT altura FROM ficha_descricao_fisica WHERE ficha_id = ?",
                Integer.class, ficha)).isEqualTo(170);
    }

    private static AparenciaRequest altura(int altura) {
        return new AparenciaRequest(altura, null, 40, "castanhos", "preto", null, null, null);
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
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
