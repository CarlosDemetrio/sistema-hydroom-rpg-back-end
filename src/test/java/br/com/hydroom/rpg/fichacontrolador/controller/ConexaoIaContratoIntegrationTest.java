package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.filter.RefreshAuthoritiesFilter;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Com a sessão do site e o filtro que relê o papel no banco, como em produção. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Rotas das conexões de IA")
class ConexaoIaContratoIntegrationTest {

    private static final String ADMIN = "/api/v1/admin/ia";
    private static final String CONEXOES = "/api/v1/ia/conexoes";
    private static final String CHAVE = "/api/v1/jogos/{jogo}/ia/conexoes/chave";
    private static final String PEDIDO = "{\"nome\":\"Claude\",\"nivel\":\"PROPOR\",\"dias\":30}";

    @Autowired private WebApplicationContext context;
    @Autowired private RefreshAuthoritiesFilter filtroDoSite;
    @Autowired private UsuarioRepository usuarios;

    private MockMvc mockMvc;
    private Usuario mestre;
    private Usuario admin;
    private Integer jogo;

    @BeforeEach
    void montar() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).addFilters(filtroDoSite).build();
        mestre = usuario("MESTRE", TipoUsuario.USUARIO);
        admin = usuario("MESTRE", TipoUsuario.ADMIN);
        jogo = JsonPath.read(corpo(como(mestre, post("/api/v1/jogos").content("{\"nome\":\"Mesa da IA\"}"))
                .andExpect(status().isCreated())), "$.id");
    }

    @Test
    @DisplayName("Nasce desligado; só o administrador lê e muda o interruptor")
    void interruptor() throws Exception {
        como(mestre, get("/api/v1/ia/estado")).andExpect(status().isOk())
                .andExpect(jsonPath("$.ligada").value(false))
                .andExpect(jsonPath("$.enderecoMcp").value("http://localhost:4201/mcp"));
        como(mestre, post(CHAVE, jogo).content(PEDIDO)).andExpect(status().isConflict());

        como(mestre, get(ADMIN)).andExpect(status().isForbidden());
        como(mestre, put(ADMIN).content("{\"ligada\":true}")).andExpect(status().isForbidden());
        como(admin, put(ADMIN).content("{}")).andExpect(status().isBadRequest());

        ligar();
        como(admin, get(ADMIN)).andExpect(status().isOk()).andExpect(jsonPath("$.ligada").value(true));
        como(mestre, get("/api/v1/ia/estado")).andExpect(jsonPath("$.ligada").value(true));
    }

    @Test
    @DisplayName("A chave aparece uma vez, sem cache e fora do log; a lista mostra só o final")
    void criarListarERevogar(CapturedOutput saida) throws Exception {
        ligar();
        String criada = corpo(como(mestre, post(CHAVE, jogo).content(PEDIDO)).andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.conexao.jogoId").value(jogo))
                .andExpect(jsonPath("$.conexao.tipo").value("CHAVE")));
        String chave = JsonPath.read(criada, "$.chave");
        Integer id = JsonPath.read(criada, "$.conexao.id");

        String lista = corpo(como(mestre, get(CONEXOES)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].nome").value("Claude"))
                .andExpect(jsonPath("$[0].jogoNome").value("Mesa da IA"))
                .andExpect(jsonPath("$[0].nivel").value("PROPOR"))
                .andExpect(jsonPath("$[0].final4").value(chave.substring(chave.length() - 4))));
        for (String resposta : List.of(criada, lista)) {
            assertThat(resposta).doesNotContainIgnoringCase("resumo");
        }
        assertThat(lista).doesNotContain(chave);
        // O registro de resposta do Spring está ligado neste perfil: sem isso, o teste não provaria nada
        assertThat(saida.getAll()).contains("Writing [").doesNotContain(chave.substring(4, 20));

        Usuario outro = usuario("MESTRE", TipoUsuario.USUARIO);
        como(outro, get(CONEXOES)).andExpect(jsonPath("$.length()").value(0));
        como(outro, delete(CONEXOES + "/{id}", id)).andExpect(status().isNotFound());
        como(mestre, delete(CONEXOES + "/{id}", id)).andExpect(status().isNoContent());
        como(mestre, get(CONEXOES)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("Quem não é Mestre do jogo não cria, nem o administrador; pedido inválido dá 400")
    void recusas() throws Exception {
        ligar();
        for (Usuario pessoa : List.of(admin, usuario("MESTRE", TipoUsuario.USUARIO), usuario("JOGADOR", TipoUsuario.USUARIO))) {
            como(pessoa, post(CHAVE, jogo).content(PEDIDO)).andExpect(status().isForbidden());
        }
        for (String pedido : List.of("{}", PEDIDO.replace("30", "31"), PEDIDO.replace("PROPOR", "APLICAR"),
                PEDIDO.replace("Claude", "a".repeat(61)), PEDIDO.replace("Claude", " "))) {
            como(mestre, post(CHAVE, jogo).content(pedido)).andExpect(status().isBadRequest());
        }
        mockMvc.perform(get(CONEXOES)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Sem dizer a validade, a chave vale 90 dias")
    void validadePadrao() throws Exception {
        ligar();
        String criada = corpo(como(mestre, post(CHAVE, jogo).content("{\"nome\":\"Claude\",\"nivel\":\"LEITURA\"}"))
                .andExpect(status().isCreated()));
        String expira = JsonPath.read(criada, "$.conexao.expiraEm");
        assertThat(expira).startsWith(java.time.LocalDate.now().plusDays(90).toString());
    }

    private void ligar() throws Exception {
        como(admin, put(ADMIN).content("{\"ligada\":true}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.ligada").value(true));
    }

    private Usuario usuario(String papel, TipoUsuario tipo) {
        String id = UUID.randomUUID().toString();
        return usuarios.save(Usuario.builder().nome("Pessoa " + id).email(id + "@test.com").provider("google")
                .providerId(id).role(papel).tipoUsuario(tipo).build());
    }

    private ResultActions como(Usuario usuario, MockHttpServletRequestBuilder rota) throws Exception {
        return mockMvc.perform(rota.contentType("application/json")
                .with(oauth2Login().attributes(a -> a.put("email", usuario.getEmail()))));
    }

    private static String corpo(ResultActions resposta) throws Exception {
        return resposta.andReturn().getResponse().getContentAsString();
    }
}
