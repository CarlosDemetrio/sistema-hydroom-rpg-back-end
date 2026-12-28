package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dois pedidos ao mesmo tempo na mesma ficha. O H2 não prova a trava: para PostgreSQL, rodar com
 * TESTE_PG_URL, TESTE_PG_DRIVER, TESTE_PG_DIALETO, TESTE_PG_USUARIO e TESTE_PG_SENHA.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${TESTE_PG_URL:jdbc:h2:mem:subida;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE}",
        "spring.datasource.driver-class-name=${TESTE_PG_DRIVER:org.h2.Driver}",
        "spring.jpa.properties.hibernate.dialect=${TESTE_PG_DIALETO:org.hibernate.dialect.H2Dialect}",
        "spring.datasource.username=${TESTE_PG_USUARIO:sa}",
        "spring.datasource.password=${TESTE_PG_SENHA:}"})
@ActiveProfiles("test")
@DisplayName("Subir de nível — pedidos ao mesmo tempo")
class SubirDeNivelConcorrenciaTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transacoes;
    @Autowired private EntityManager entityManager;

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
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogoId, "Alvo", mestre.getId(), null, null, null, null, null, false)).getId();
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", fichaId);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 0 WHERE ficha_id = ?", fichaId);
    }

    @Test
    @DisplayName("Duas concessões juntas somam o XP e a ficha termina cheia")
    void duasConcessoes() throws Exception {
        aoMesmoTempo(
                () -> fichaService.concederXp(fichaId, new ConcederXpRequest(3000L, null)),
                () -> fichaService.concederXp(fichaId, new ConcederXpRequest(3000L, null)));

        assertThat(jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, fichaId)).isEqualTo(6000L);
        Map<String, Object> vida = vida();
        assertThat(vida.get("vida_atual")).isEqualTo(vida.get("vida_total"));
    }

    @Test
    @DisplayName("Subida e dano juntos: o dano vale por inteiro depois, ou a subida o cura")
    void subidaEDano() throws Exception {
        aoMesmoTempo(
                () -> fichaService.concederXp(fichaId, new ConcederXpRequest(3000L, null)),
                () -> vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest(
                        UUID.randomUUID().toString(), TipoAcaoSessao.VIDA, -1, null, null, null, null))));

        Map<String, Object> vida = vida();
        int total = (Integer) vida.get("vida_total");
        assertThat((Integer) vida.get("vida_atual")).isIn(total, total - 1);
    }

    @Test
    @DisplayName("Pontos e dano nas duas ordens, pontos em dobro, desfazer e refazer, XP e pontos")
    void pontosEDano() throws Exception {
        subida();
        sobrepostos(true, () -> base(11), () -> dano(-5));
        assertThat(atualETotal()).containsExactly(23, 28);
        subida();
        sobrepostos(true, () -> dano(-5), () -> base(11));
        assertThat(atualETotal()).containsExactly(23, 28);
        subida();
        sobrepostos(true, () -> base(11), () -> base(11));
        assertThat(atualETotal()).containsExactly(28, 28);
        subida();
        base(11);
        dano(-5);
        sobrepostos(true, () -> base(7), () -> base(11));
        assertThat(atualETotal()).containsExactly(23, 28);
        subida();
        base(11);
        dano(-5);
        sobrepostos(true, () -> fichaService.concederXp(fichaId, new ConcederXpRequest(20000L, null)), () -> base(12));
        assertThat(atualETotal().get(0)).isEqualTo(atualETotal().get(1));
    }

    @Test
    @DisplayName("Vida gravada pela ficha junto com distribuir pontos não se perde")
    void vidaGravadaEPontos() throws Exception {
        subida();
        sobrepostos(true, () -> vidaService.atualizarVida(fichaId, new AtualizarVidaRequest(3, null, null)),
                () -> base(11));
        assertThat(atualETotal()).containsExactly(7, 28);
    }

    @Test
    @DisplayName("Marcar como morta junto com dar XP não deixa a morta com vida cheia")
    void mortaEXp() throws Exception {
        // Sem gravar antes de soltar o outro: quem tem de segurá-lo é a trava da leitura
        sobrepostos(false, () -> fichaService.atualizarStatus(fichaId, FichaStatus.MORTA),
                () -> fichaService.concederXp(fichaId, new ConcederXpRequest(3000L, null)));

        assertThat(jdbc.queryForObject("SELECT status FROM fichas WHERE id = ?", String.class, fichaId))
                .isEqualTo("MORTA");
        assertThat(jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, fichaId)).isEqualTo(3000L);
        assertThat(vida().get("vida_atual")).isEqualTo(0);
    }

    /** Ficha cheia, com 9 de vida, que acabou de subir e tem pontos para distribuir. */
    private void subida() {
        montar();
        jdbc.update("UPDATE niveis_config SET pontos_atributo = 20, limitador_atributo = 100 WHERE jogo_id = ?", jogoId);
        jdbc.update("UPDATE ficha_atributos SET base = 7 WHERE ficha_id = ? AND atributo_config_id = ?", fichaId, vigor());
        fichaService.recalcularFicha(fichaId);
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", fichaId);
        fichaService.concederXp(fichaId, new ConcederXpRequest(3000L, null));
    }

    private Long vigor() {
        return jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND abreviacao = 'VIG'",
                Long.class, jogoId);
    }

    private void base(int pontos) {
        fichaService.atualizarAtributos(fichaId, List.of(new AtualizarAtributoRequest(vigor(), pontos, null, null)));
    }

    private void dano(int valor) {
        vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest(
                UUID.randomUUID().toString(), TipoAcaoSessao.VIDA, valor, null, null, null, null)));
    }

    private List<Integer> atualETotal() {
        Map<String, Object> vida = vida();
        return List.of((Integer) vida.get("vida_atual"), (Integer) vida.get("vida_total"));
    }

    /** O primeiro faz e segura a transação; o segundo começa; só então o primeiro confirma. */
    private void sobrepostos(boolean gravarAntes, Runnable um, Runnable outro) throws Exception {
        CompletableFuture<Void> segundo = new TransactionTemplate(transacoes).execute(status -> {
            um.run();
            if (gravarAntes) {
                entityManager.flush();
            }
            CompletableFuture<Void> tarefa = CompletableFuture.runAsync(() -> {
                autenticar();
                outro.run();
            });
            try {
                Thread.sleep(1200);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            return tarefa;
        });
        segundo.get(60, TimeUnit.SECONDS);
    }

    private Map<String, Object> vida() {
        return jdbc.queryForMap("SELECT vida_atual, vida_total FROM ficha_vida WHERE ficha_id = ?", fichaId);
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
