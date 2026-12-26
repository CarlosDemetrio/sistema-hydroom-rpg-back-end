package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ClasseConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("Pacote pronto com gravação no meio da montagem")
class PacoteProntoConcorrenciaTest extends LigacaoTestBase {

    private static final String URL = "/api/v1/jogos/{j}/pacote-regras";

    @Autowired private WebApplicationContext contexto;
    @Autowired private PlatformTransactionManager transacoes;
    @Autowired private PacotesProntos prontos;
    @MockitoSpyBean private ClasseConfiguracaoService classes;
    @MockitoSpyBean private HabilidadeConfigService habilidades;

    private MockHttpServletResponse resposta(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        return mvc.perform(pedido.contentType("application/json")
                        .with(authentication(new UsernamePasswordAuthenticationToken(quem.getEmail(), null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole()))))))
                .andReturn().getResponse();
    }

    private String corpo(MockHttpServletResponse resposta) throws Exception {
        assertThat(resposta.getStatus()).isEqualTo(200);
        return resposta.getContentAsString(StandardCharsets.UTF_8);
    }

    private long versao() {
        return jdbc.queryForObject("select versao_regras from jogos where id = ?", Long.class, jogo.getId());
    }

    /** Outra thread é outra conexão: grava e confirma enquanto o pedido daqui está no meio. */
    private void emOutraConexao(Runnable gravacao) {
        try {
            CompletableFuture.runAsync(gravacao).get(20, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void criarGenero(String nome) {
        try {
            pedir(mestre, post("/api/v1/configuracoes/generos")
                    .content("{\"jogoId\":%d,\"nome\":\"%s\"}".formatted(jogo.getId(), nome)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<?, ?> guardados() {
        return (Map<?, ?>) ReflectionTestUtils.getField(prontos, "guardados");
    }

    @Test
    @DisplayName("Gravação no meio da montagem: nada velho fica na versão nova")
    void gravacaoNoMeio() throws Exception {
        long antes = versao();
        AtomicBoolean uma = new AtomicBoolean();
        doAnswer(chamada -> {
            if (uma.compareAndSet(false, true)) {
                emOutraConexao(() -> criarGenero("Entrou no meio"));
            }
            return chamada.callRealMethod();
        }).when(habilidades).listar(anyLong());

        var primeira = resposta(dono, get(URL, jogo.getId()));
        var segunda = resposta(dono, get(URL, jogo.getId()));

        assertThat(primeira.getHeader("X-Selo")).startsWith("JOGADOR-" + antes + "-");
        assertThat(segunda.getHeader("X-Selo")).startsWith("JOGADOR-" + (antes + 1) + "-");
        assertThat(corpo(segunda)).contains("Entrou no meio");
    }

    @Test
    @DisplayName("Concessão no meio da montagem não entra no que é guardado para quem não tem segredo")
    void concessaoNoMeio() throws Exception {
        String segredo = "Segredo Concedido No Meio";
        Long vantagem = id(mestre, post("/api/v1/configuracoes/vantagens").content(
                ("{\"jogoId\":%d,\"nome\":\"%s\",\"formulaCusto\":\"0\",\"nivelMaximo\":1,"
                        + "\"tipoVantagem\":\"INSOLITUS\"}").formatted(jogo.getId(), segredo)));
        Long ficha = id(dono, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Aria\"}".formatted(jogo.getId())));
        AtomicBoolean uma = new AtomicBoolean();
        doAnswer(chamada -> {
            if (uma.compareAndSet(false, true)) {
                emOutraConexao(() -> {
                    try {
                        pedir(mestre, post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", ficha, vantagem));
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                });
            }
            return chamada.callRealMethod();
        }).when(classes).listar(anyLong());

        assertThat(corpo(resposta(dono, get(URL, jogo.getId())))).doesNotContain(segredo);
        // outro sem segredo recebe o que ficou guardado
        assertThat(corpo(resposta(outro, get(URL, jogo.getId())))).doesNotContain(segredo);
        assertThat(corpo(resposta(dono, get(URL, jogo.getId())))).contains(segredo);
    }

    @Test
    @DisplayName("Gravações sobrepostas somam duas versões; a desfeita não muda nada")
    void sobrepostasEDesfeita() throws Exception {
        long antes = versao();
        new TransactionTemplate(transacoes).executeWithoutResult(t -> {
            criarGenero("Primeiro");
            emOutraConexao(() -> criarGenero("Segundo"));
        });
        assertThat(versao()).isEqualTo(antes + 2);

        String selo = resposta(dono, get(URL, jogo.getId())).getHeader("X-Selo");
        int entradas = guardados().size();
        new TransactionTemplate(transacoes).executeWithoutResult(t -> {
            criarGenero("Desfeito");
            t.setRollbackOnly();
        });

        assertThat(versao()).isEqualTo(antes + 2);
        assertThat(enviados()).isEmpty();
        assertThat(resposta(dono, get(URL, jogo.getId()).param("selo", selo)).getStatus()).isEqualTo(204);
        assertThat(guardados()).hasSize(entradas);
    }

    @Test
    @DisplayName("Sem evento nenhum, o selo velho recebe o novo depois de uma gravação")
    void seloVelho() throws Exception {
        String selo = resposta(dono, get(URL, jogo.getId())).getHeader("X-Selo");
        criarGenero("Gênero novo");

        var depois = resposta(dono, get(URL, jogo.getId()).param("selo", selo));
        assertThat(corpo(depois)).contains("Gênero novo");
        assertThat(depois.getHeader("X-Selo")).isNotEqualTo(selo);
    }

    @Test
    @DisplayName("Montagem que falha responde 500 sem guardar, com os cabeçalhos do Spring")
    void falhaNaMontagem() throws Exception {
        doThrow(new IllegalStateException("banco caiu")).when(habilidades).listar(anyLong());
        var falhou = resposta(dono, get(URL, jogo.getId()));
        assertThat(falhou.getStatus()).isEqualTo(500);
        assertThat(falhou.getHeader("Cache-Control")).isEqualTo("no-cache, no-store, max-age=0, must-revalidate");
        assertThat(falhou.getHeader("X-Selo")).isNull();

        org.mockito.Mockito.reset(habilidades);
        assertThat(corpo(resposta(dono, get(URL, jogo.getId())))).contains("\"habilidades\"");
    }
}
