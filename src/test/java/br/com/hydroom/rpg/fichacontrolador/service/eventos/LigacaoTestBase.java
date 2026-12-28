package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.AbstractMockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/**
 * Chama os endpoints de verdade, com commit, e anota o que seria enviado pelo canal. Banco
 * próprio porque nada é desfeito no final.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties =
        "spring.datasource.url=jdbc:h2:mem:ligacao;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
abstract class LigacaoTestBase {

    @Autowired private WebApplicationContext context;
    @Autowired protected UsuarioRepository usuarioRepository;
    @Autowired protected JogoParticipanteRepository participanteRepository;
    @Autowired protected JogoService jogoService;
    @Autowired protected JdbcTemplate jdbc;

    @MockitoBean private CanalEventos canal;
    @MockitoBean protected ArmazenamentoImagens armazenamento;

    private final List<Envio> envios = new CopyOnWriteArrayList<>();
    private final Map<String, String> apelidos = new ConcurrentHashMap<>();
    private MockMvc mockMvc;

    protected Usuario mestre;
    protected Usuario dono;
    protected Usuario outro;
    protected Jogo jogo;

    private record Envio(List<String> destinos, Evento evento) {
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void montarCenario() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        doAnswer(chamada -> {
            envios.add(new Envio(List.copyOf(chamada.getArgument(0)), chamada.getArgument(1)));
            return null;
        }).when(canal).enviar(anyCollection(), any(Evento.class));

        mestre = usuario("mestre", "MESTRE");
        dono = usuario("dono", "JOGADOR");
        outro = usuario("outro", "JOGADOR");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Ligação " + UUID.randomUUID()).build());
        SecurityContextHolder.clearContext();
        participar(dono);
        participar(outro);
        envios.clear();
    }

    protected Usuario usuario(String apelido, String role) {
        String id = UUID.randomUUID().toString();
        apelidos.put(id + "@test.com", apelido);
        return usuarioRepository.save(Usuario.builder()
                .nome(apelido).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    protected JogoParticipante participar(Usuario usuario) {
        return participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(usuario).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    /** Faz o pedido, exige sucesso e devolve o corpo. */
    protected String pedir(Usuario quem, AbstractMockHttpServletRequestBuilder<?> pedido) throws Exception {
        var resposta = responder(quem, pedido);
        assertThat(resposta.getStatus())
                .as(resposta.getContentAsString(StandardCharsets.UTF_8))
                .isBetween(200, 299);
        return resposta.getContentAsString(StandardCharsets.UTF_8);
    }

    /** Faz o pedido e devolve a resposta, seja qual for o status. */
    protected MockHttpServletResponse responder(Usuario quem, AbstractMockHttpServletRequestBuilder<?> pedido)
            throws Exception {
        envios.clear();
        if (!(pedido instanceof AbstractMockMultipartHttpServletRequestBuilder<?>)) {
            pedido.contentType("application/json");
        }
        return mockMvc.perform(pedido
                        .with(authentication(new UsernamePasswordAuthenticationToken(quem.getEmail(), null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole()))))))
                .andReturn().getResponse();
    }

    protected Long id(Usuario quem, AbstractMockHttpServletRequestBuilder<?> pedido) throws Exception {
        return ((Number) JsonPath.read(pedir(quem, pedido), "$.id")).longValue();
    }

    /**
     * O que saiu no último pedido, uma linha por evento:
     * {@code tipo/parte [quem recebe] resumo}.
     */
    protected List<String> enviados() {
        return envios.stream().map(e -> {
            Evento evento = e.evento();
            String parte = evento.parte() == null ? "" : "/" + evento.parte();
            List<String> quem = e.destinos().stream()
                    .map(email -> apelidos.getOrDefault(email, email)).sorted().toList();
            return evento.tipo() + parte + " " + quem + (evento.resumo() == null ? "" : " " + evento.resumo());
        }).toList();
    }

    protected Long umId(String tabela) {
        return jdbc.queryForObject(
                "select min(id) from " + tabela + " where jogo_id = ? and deleted_at is null",
                Long.class, jogo.getId());
    }
}
