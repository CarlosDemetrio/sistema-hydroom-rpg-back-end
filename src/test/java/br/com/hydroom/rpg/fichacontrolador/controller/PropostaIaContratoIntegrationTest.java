package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import br.com.hydroom.rpg.fichacontrolador.service.ia.PropostaService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Contrato das rotas de proposta. Sem {@code @Transactional}: aplicar e desfazer usam transação própria e
 * não veriam o que o teste ainda não gravou.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:propostascontrato;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Rotas das propostas da IA")
class PropostaIaContratoIntegrationTest {

    private static final String PROPOSTA = "/api/v1/ia/propostas/{id}";
    private static final String DO_JOGO = "/api/v1/jogos/{jogo}/ia/propostas";

    @Autowired private WebApplicationContext context;
    @Autowired private PropostaService propostaService;
    @Autowired private JogoService jogoService;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private CanalEventos canal;

    private MockMvc mockMvc;
    private Usuario mestre;
    private Usuario jogador;
    private Long jogo;

    @BeforeEach
    void montar() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        entrar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build()).getId();
        participanteRepository.save(JogoParticipante.builder().jogo(jogoRepository.findById(jogo).orElseThrow())
                .usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    @AfterEach
    void sair() {
        TestSecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Conferir, aplicar, ver no histórico e desfazer")
    void caminhoInteiro() throws Exception {
        canal.abrir(jogador.getEmail(), "celular");
        canal.abrir(mestre.getEmail(), "computador");
        Long id = propor(AcaoIa.CRIAR, "Agênero", Map.of("descricao", "<img onerror=x>"));

        como(mestre, get(PROPOSTA, id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.jogoId").value(jogo))
                .andExpect(jsonPath("$.jogoNome").value(startsWith("Jogo ")))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.origemNome").value("Claude"))
                .andExpect(jsonPath("$.pessoasConectadas").value(1))
                .andExpect(jsonPath("$.fichasAfetadas").value(0))
                .andExpect(jsonPath("$.antes[0].dados").value(nullValue()))
                .andExpect(jsonPath("$.depois[0].tipo").value("GENERO"))
                .andExpect(jsonPath("$.depois[0].dados.descricao").value("<img onerror=x>"))
                .andExpect(jsonPath("$.exclusoes").isEmpty());

        como(mestre, post(PROPOSTA + "/aplicar", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APLICADA"))
                .andExpect(jsonPath("$.aplicadaPor").value(mestre.getNome()));
        como(mestre, post(PROPOSTA + "/aplicar", id)).andExpect(status().isConflict());

        var desfazer = como(mestre, post(DO_JOGO + "/desfazer", jogo)).andExpect(status().isCreated())
                .andExpect(header().doesNotExist("X-Fichas-Recalculadas"))
                .andExpect(jsonPath("$.desfazDe").value(id))
                .andExpect(jsonPath("$.exclusoes[0].nome").value("Agênero"));
        Integer inversa = JsonPath.read(desfazer.andReturn().getResponse().getContentAsString(), "$.id");

        como(mestre, get(DO_JOGO, jogo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(inversa, id.intValue())))
                .andExpect(jsonPath("$.content[0].podeDesfazer").value(false))
                .andExpect(jsonPath("$.content[1].podeDesfazer").value(true))
                .andExpect(jsonPath("$.content[1].antes").doesNotExist());

        como(mestre, post(PROPOSTA + "/aplicar", inversa)).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value(containsString("exclusões")));
        como(mestre, post(PROPOSTA + "/aplicar", inversa).content("{\"confirmaExclusoes\":true}"))
                .andExpect(status().isOk());
        como(mestre, get(PROPOSTA, id)).andExpect(jsonPath("$.status").value("DESFEITA"));
    }

    @Test
    @DisplayName("Recusar guarda a decisão, e a proposta recusada não é aplicada")
    void recusar() throws Exception {
        Long id = propor(AcaoIa.CRIAR, "Agênero", Map.of());
        como(mestre, post(PROPOSTA + "/recusar", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADA"));
        como(mestre, post(PROPOSTA + "/aplicar", id)).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Quem está fora do jogo recebe 404; o jogador, 403; sem login, 401")
    void acesso() throws Exception {
        Long id = propor(AcaoIa.CRIAR, "Agênero", Map.of());
        Usuario deOutroJogo = usuario("MESTRE");

        for (var rota : List.of(get(PROPOSTA, id), post(PROPOSTA + "/aplicar", id), post(PROPOSTA + "/recusar", id))) {
            como(deOutroJogo, rota).andExpect(status().isNotFound());
        }
        for (var rota : List.of(get(PROPOSTA, id), post(PROPOSTA + "/aplicar", id), post(PROPOSTA + "/recusar", id),
                get(DO_JOGO, jogo), post(DO_JOGO + "/desfazer", jogo))) {
            como(jogador, rota).andExpect(status().isForbidden());
        }
        como(deOutroJogo, get(DO_JOGO, jogo)).andExpect(status().isForbidden());
        TestSecurityContextHolder.clearContext();
        mockMvc.perform(get(PROPOSTA, id)).andExpect(status().isUnauthorized());
        como(mestre, get(PROPOSTA, id)).andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    @DisplayName("Não há rota para criar proposta")
    void semRotaDeCriar() throws Exception {
        como(mestre, post(DO_JOGO, jogo).content("{}")).andExpect(status().isMethodNotAllowed());
    }

    private Long propor(AcaoIa acao, String genero, Map<String, Object> campos) {
        entrar(mestre);
        return propostaService.propor(jogo, "Claude", "Um gênero a mais",
                List.of(new OperacaoIa(acao, TipoCadastroIa.GENERO, genero, new HashMap<>(campos)))).getId();
    }

    private Usuario usuario(String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder().nome("Pessoa " + id).email(id + "@test.com")
                .provider("google").providerId(id).role(papel).build());
    }

    private static UsernamePasswordAuthenticationToken credencial(Usuario usuario) {
        return new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole())));
    }

    private void entrar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(credencial(usuario));
    }

    private ResultActions como(Usuario usuario, MockHttpServletRequestBuilder rota) throws Exception {
        return mockMvc.perform(rota.with(authentication(credencial(usuario))).contentType("application/json"));
    }
}
