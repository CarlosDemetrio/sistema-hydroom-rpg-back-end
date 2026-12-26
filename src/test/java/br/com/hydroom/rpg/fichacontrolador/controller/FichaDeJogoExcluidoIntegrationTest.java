package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Gravação confirmada e cada pedido na própria transação, como em produção; por isso o banco próprio. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:jogoexcluido;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@DisplayName("BE-105: ficha de jogo excluído não existe")
class FichaDeJogoExcluidoIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private JogoService jogoService;
    @Autowired private PlatformTransactionManager transacoes;
    @Autowired private JdbcTemplate jdbc;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping rotas;

    private MockMvc mockMvc;
    private Usuario mestre;
    private Usuario dono;
    private Usuario outro;
    private Usuario deFora;
    private Usuario admin;
    private Long vivo;
    private Long excluido;
    private Long fichaViva;
    private Long ficha;

    @BeforeEach
    void montar() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mestre = usuario("MESTRE");
        dono = usuario("JOGADOR");
        outro = usuario("JOGADOR");
        deFora = usuario("JOGADOR");
        admin = usuario("ADMIN");
        vivo = jogoComJogadores();
        excluido = jogoComJogadores();
        fichaViva = fichaDoDono(vivo);
        ficha = fichaDoDono(excluido);
    }

    /** Como a rota de exclusão faz hoje, e como ficaram os excluídos antigos, com as participações de pé. */
    @ParameterizedTest(name = "participações encerradas: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("Detalhe, leitura e gravação respondem 404 a todos")
    void todosRecebem404(boolean encerrandoParticipacoes) throws Exception {
        excluir(encerrandoParticipacoes);

        List<String> erros = new ArrayList<>();
        for (Usuario quem : List.of(dono, mestre, outro, deFora, admin)) {
            esperar(erros, quem, get("/api/v1/fichas/{f}", ficha), "detalhe", 404);
            esperar(erros, quem, get("/api/v1/fichas/{f}/resumo", ficha), "resumo", 404);
            esperar(erros, quem, post("/api/v1/fichas/{f}/anotacoes", ficha)
                    .content("{\"titulo\":\"Nova\",\"conteudo\":\"Texto\",\"tipoAnotacao\":\"JOGADOR\"}"), "anotar", 404);
        }
        assertThat(erros).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from fichas where id = ? and deleted_at is null",
                Long.class, ficha)).as("a ficha continua gravada").isOne();
    }

    /** As rotas vêm do Spring: rota nova de ficha entra sozinha. */
    @ParameterizedTest(name = "participações encerradas: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("Nenhuma rota que parte da ficha responde 500 nem atende")
    void nenhumaRotaAtende(boolean encerrandoParticipacoes) throws Exception {
        excluir(encerrandoParticipacoes);

        List<String> erros = new ArrayList<>();
        for (String rota : rotasDaFicha()) {
            String[] partes = rota.split(" ");
            String url = partes[1].replaceFirst("\\{[^}]+}", ficha.toString()).replaceAll("\\{[^}]+}", "1");
            for (Usuario quem : List.of(dono, mestre, admin)) {
                var resposta = pedir(quem, request(HttpMethod.valueOf(partes[0]), url).content("{}"));
                if (resposta.getStatus() < 400 || resposta.getStatus() >= 500) {
                    erros.add(quem.getRole() + " " + rota + " -> " + resposta.getStatus() + " "
                            + resposta.getContentAsString());
                }
            }
        }
        assertThat(erros).isEmpty();
    }

    @Test
    @DisplayName("Jogo que existe: quem é de fora segue com 403 e Minhas fichas mostra a dele")
    void jogoVivoNaoMuda() throws Exception {
        excluir(true);

        List<String> erros = new ArrayList<>();
        esperar(erros, deFora, get("/api/v1/fichas/{f}", fichaViva), "detalhe", 403);
        esperar(erros, outro, get("/api/v1/fichas/{f}", fichaViva), "detalhe", 403);
        for (Usuario quem : List.of(dono, mestre)) {
            esperar(erros, quem, get("/api/v1/fichas/{f}", fichaViva), "detalhe", 200);
        }
        assertThat(erros).isEmpty();

        var minhas = pedir(dono, get("/api/v1/jogos/{j}/fichas/minhas", vivo));
        assertThat(minhas.getStatus()).isEqualTo(200);
        assertThat(JsonPath.<List<Integer>>read(minhas.getContentAsString(), "$[*].id"))
                .containsExactly(fichaViva.intValue());
        assertThat(pedir(dono, get("/api/v1/jogos/{j}/fichas/minhas", excluido)).getStatus()).isEqualTo(404);
    }

    private List<String> rotasDaFicha() {
        List<String> lista = new ArrayList<>();
        rotas.getHandlerMethods().forEach((info, handler) -> info.getPatternValues().stream()
                .filter(c -> c.startsWith("/api/v1/fichas/{"))
                .forEach(c -> info.getMethodsCondition().getMethods()
                        .forEach(m -> lista.add(m.name() + " " + c))));
        Collections.sort(lista);
        assertThat(lista).hasSizeGreaterThanOrEqualTo(60);
        return lista;
    }

    private void esperar(List<String> erros, Usuario quem, MockHttpServletRequestBuilder pedido, String nome,
                         int esperado) throws Exception {
        var resposta = pedir(quem, pedido);
        if (resposta.getStatus() != esperado) {
            erros.add(quem.getNome() + " " + nome + " -> " + resposta.getStatus() + " " + resposta.getContentAsString());
        }
    }

    private MockHttpServletResponse pedir(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        return mockMvc.perform(pedido.with(authentication(new UsernamePasswordAuthenticationToken(
                        quem.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole())))))
                .contentType("application/json")).andReturn().getResponse();
    }

    private void excluir(boolean encerrandoParticipacoes) throws Exception {
        if (encerrandoParticipacoes) {
            assertThat(pedir(mestre, delete("/api/v1/jogos/{id}", excluido)).getStatus()).isEqualTo(204);
            return;
        }
        new TransactionTemplate(transacoes)
                .executeWithoutResult(t -> jogoRepository.findById(excluido).orElseThrow().delete());
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder().nome(role + " " + id.substring(0, 4))
                .email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private Long jogoComJogadores() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build());
        SecurityContextHolder.clearContext();
        for (Usuario quem : List.of(dono, outro)) {
            participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(quem)
                    .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        }
        return jogo.getId();
    }

    private Long fichaDoDono(Long jogoId) throws Exception {
        var criada = pedir(dono, post("/api/v1/jogos/{j}/fichas", jogoId)
                .content("{\"jogoId\":%d,\"nome\":\"Aria\"}".formatted(jogoId)));
        assertThat(criada.getStatus()).as(criada.getContentAsString()).isEqualTo(201);
        return ((Number) JsonPath.read(criada.getContentAsString(), "$.id")).longValue();
    }
}
