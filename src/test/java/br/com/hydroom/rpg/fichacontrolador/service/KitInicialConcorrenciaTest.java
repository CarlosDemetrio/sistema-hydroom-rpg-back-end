package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.KitInicialRequest.ItemDoKit;
import br.com.hydroom.rpg.fichacontrolador.dto.response.KitInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

/** Duas transações de verdade: sem {@code @Transactional} no teste. */
@SpringBootTest
@ActiveProfiles("test")
// Banco próprio: o que aqui é gravado de verdade não sobra para as outras classes
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:kitcorrida;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@DisplayName("Kit inicial x Mochila ao mesmo tempo")
class KitInicialConcorrenciaTest {

    @Autowired private FichaService fichaService;
    @Autowired private KitInicialFichaService kitService;
    @Autowired private FichaItemService itemService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private Eventos eventos;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
        // Aqui nada é desfeito: os itens do kit travariam a limpeza das outras classes
        jdbc.update("DELETE FROM ficha_itens");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"equipar", "desequipar", "durabilidade", "remover"})
    @DisplayName("Mexer no item enquanto a escolha é trocada não traz de volta o que saiu")
    void mochilaEsperaATrocaDeEscolha(String acao) throws Exception {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        autenticar(mestre);
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Corrida " + id).build());
        Long classe = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals("Guerreiro")).findFirst().orElseThrow().getId();
        Long ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, classe, null, null, null, false)).getId();

        List<KitInicialResponse.Item> opcoes = kitService.obter(ficha, mestre.getId()).grupos().getFirst().opcoes();
        ItemDoKit antiga = new ItemDoKit(opcoes.get(0).origem(), opcoes.get(0).equipamentoId());
        ItemDoKit nova = new ItemDoKit(opcoes.get(1).origem(), opcoes.get(1).equipamentoId());
        Long item = kitService.salvar(ficha, new KitInicialRequest(null, List.of(antiga), null), mestre.getId())
                .grupos().getFirst().opcoes().get(0).fichaItemId();
        jdbc.update("UPDATE ficha_itens SET duracao_atual = 5 WHERE id = ?", item);

        CountDownLatch trocou = new CountDownLatch(1);
        CountDownLatch solta = new CountDownLatch(1);
        // Para a troca depois de remover o item antigo e antes do commit
        doAnswer(chamada -> {
            trocou.countDown();
            aguardar(solta);
            return chamada.callRealMethod();
        }).when(eventos).ficha(any(), any(), eq("mudou o kit inicial"));

        CompletableFuture<Void> troca = emOutraThread(mestre, () -> kitService.salvar(ficha,
                new KitInicialRequest(null, List.of(nova), null), mestre.getId()));
        aguardar(trocou);
        CompletableFuture<Void> mochila = emOutraThread(mestre, () -> {
            switch (acao) {
                case "equipar" -> itemService.equiparItem(ficha, item, mestre.getId());
                case "desequipar" -> itemService.desequiparItem(ficha, item, mestre.getId());
                case "durabilidade" -> itemService.decrementarDurabilidade(
                        ficha, item, new FichaItemDuracaoRequest(1, false), mestre.getId());
                default -> itemService.removerItem(ficha, item, mestre.getId());
            }
        });
        Thread.sleep(500);
        solta.countDown();
        troca.get(30, TimeUnit.SECONDS);
        Throwable recusa = mochila.handle((ok, erro) -> erro).get(30, TimeUnit.SECONDS);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ficha_itens WHERE id = ? AND deleted_at IS NULL",
                Integer.class, item)).as("o item que saiu continua fora").isZero();
        assertThat(recusa).isInstanceOf(ResourceNotFoundException.class);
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
