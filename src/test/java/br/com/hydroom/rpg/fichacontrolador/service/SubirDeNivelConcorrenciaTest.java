package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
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

    private Usuario mestre;
    private Long fichaId;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@teste.local").provider("google").providerId(id).role("MESTRE").build());
        autenticar();
        Long jogoId = jogoService.criarJogo(CriarJogoRequest.builder().nome("Subida " + id).build()).getId();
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
