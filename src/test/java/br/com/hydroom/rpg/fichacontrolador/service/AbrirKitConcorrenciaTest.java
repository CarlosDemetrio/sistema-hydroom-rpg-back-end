package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.KitConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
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
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Sem {@code @Transactional}: cada thread tem a sua transação. O H2 não prova a trava do PostgreSQL. */
// Grava de verdade: por isso tem um banco só dela
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:kit-concorrencia;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=30000")
@ActiveProfiles("test")
@DisplayName("Abrir kit: dois pedidos ao mesmo tempo")
class AbrirKitConcorrenciaTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private JogoService jogoService;
    @Autowired private KitConfigRepository kitRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("As rações dos dois pedidos somam na mesma linha")
    void somamOsDois() throws Exception {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar(mestre);
        var jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Kit " + id).build());
        Long ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, null, null, null, null, false)).getId();
        Long kit = kitRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(k -> k.getNome().equals("Kit de Aventureiro")).findFirst().orElseThrow().getId();
        // Com a linha já criada, os dois pedidos disputam a mesma quantidade
        itemService.adicionarKit(ficha, kit, mestre.getId());

        var pedidos = IntStream.range(0, 2).mapToObj(i -> CompletableFuture.runAsync(() -> {
            autenticar(mestre);
            itemService.adicionarKit(ficha, kit, mestre.getId());
        }, r -> Thread.ofPlatform().start(r))).toList();
        for (var pedido : pedidos) {
            pedido.get(60, TimeUnit.SECONDS);
        }

        List<Integer> racoes = jdbc.queryForList("SELECT quantidade FROM ficha_itens WHERE ficha_id = ? "
                + "AND nome = 'Ração de Viagem' AND deleted_at IS NULL", Integer.class, ficha);
        assertThat(racoes).containsExactly(9);
    }

    private void autenticar(Usuario quem) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(quem.getEmail(), "n/a"));
    }
}
