package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.filter.RefreshAuthoritiesFilter;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional // cada teste conta pendentes e administradores do zero
@DisplayName("BE-26 - conta só entra com aprovação")
class ContaPendenteIntegrationTest {

    /** Lista fechada: rota nova nasce barrada e este teste a cobre sozinho. */
    private static final Set<String> LIVRES = Set.of(
            "GET /api/v1/usuarios/me", "POST /api/v1/auth/logout", "GET /api/public/health");

    @Autowired private WebApplicationContext context;
    @Autowired private RefreshAuthoritiesFilter refreshAuthoritiesFilter;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private RequestMappingHandlerMapping requestMappingHandlerMapping;

    private Usuario pendente;
    private Usuario admin;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity()).addFilters(refreshAuthoritiesFilter).build();
        pendente = criar(UsuarioStatus.PENDENTE, TipoUsuario.USUARIO, "JOGADOR");
        admin = criar(UsuarioStatus.ATIVO, TipoUsuario.ADMIN, "MESTRE");
    }

    private Usuario criar(UsuarioStatus status, TipoUsuario tipo, String role) {
        String email = UUID.randomUUID() + "@test.com";
        return usuarioRepository.save(Usuario.builder()
                .nome("Conta " + status).email(email).provider("google").providerId(email)
                .role(role).tipoUsuario(tipo).status(status).build());
    }

    private static OAuth2LoginRequestPostProcessor como(String email) {
        return oauth2Login().attributes(a -> a.put("email", email));
    }

    @Test
    @DisplayName("Toda rota mapeada responde 403 CONTA_PENDENTE, menos a lista permitida, e nada é gravado")
    void todasAsRotasBarradas() throws Exception {
        long jogos = jogoRepository.count();
        long usuarios = usuarioRepository.count();
        List<String> furos = new ArrayList<>();
        int testadas = 0;

        for (var info : requestMappingHandlerMapping.getHandlerMethods().keySet()) {
            var metodos = info.getMethodsCondition().getMethods();
            for (String padrao : info.getPatternValues()) {
                String caminho = padrao.replaceAll("\\{[^}]+}", "1");
                for (String metodo : metodos.isEmpty() ? List.of("GET") : metodos.stream().map(Enum::name).toList()) {
                    String rota = metodo + " " + padrao;
                    if (LIVRES.contains(rota) || padrao.equals("/error")) {
                        continue;
                    }
                    testadas++;
                    var resposta = mockMvc.perform(request(HttpMethod.valueOf(metodo), caminho)
                                    .with(como(pendente.getEmail()))
                                    .contentType(MediaType.APPLICATION_JSON).content("{}"))
                            .andReturn().getResponse();
                    if (resposta.getStatus() != 403 || !resposta.getContentAsString().contains("\"codigo\":\"CONTA_PENDENTE\"")) {
                        furos.add(rota + " -> " + resposta.getStatus());
                    }
                }
            }
        }

        assertThat(testadas).isGreaterThan(100);
        assertThat(furos).isEmpty();
        assertThat(jogoRepository.count()).isEqualTo(jogos);
        assertThat(usuarioRepository.count()).isEqualTo(usuarios);
    }

    @Test
    @DisplayName("Consultar a si mesmo devolve só nome, e-mail e status")
    void meMinimo() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me").with(como(pendente.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$.nome").value(pendente.getNome()))
                .andExpect(jsonPath("$.email").value(pendente.getEmail()))
                .andExpect(jsonPath("$.status").value("PENDENTE"));
        mockMvc.perform(post("/api/v1/auth/logout").with(como(pendente.getEmail())))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sessão sem conta no banco também é barrada")
    void contaInexistente() throws Exception {
        mockMvc.perform(get("/api/v1/jogos").with(como("ninguem@test.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CONTA_PENDENTE"));
    }

    @Test
    @DisplayName("Aprovar libera e recusar derruba, na mesma sessão")
    void aprovarERecusar() throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        mockMvc.perform(get("/api/v1/jogos").session(sessao).with(como(pendente.getEmail())))
                .andExpect(status().isForbidden());

        alterarStatus(pendente.getId(), "ATIVO").andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/jogos").session(sessao).with(como(pendente.getEmail())))
                .andExpect(status().isOk());

        alterarStatus(pendente.getId(), "BANIDO").andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/jogos").session(sessao).with(como(pendente.getEmail())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Admin filtra por status e conta os pendentes")
    void listarEContar() throws Exception {
        mockMvc.perform(get("/api/v1/admin/usuarios").param("status", "PENDENTE").with(como(admin.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(pendente.getId()));
        mockMvc.perform(get("/api/v1/admin/usuarios/pendentes/contagem").with(como(admin.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    @DisplayName("Ninguém volta para pendente nem tira o próprio acesso ou o do último admin ativo")
    void protecoes() throws Exception {
        alterarStatus(pendente.getId(), "PENDENTE").andExpect(status().isConflict());
        alterarStatus(admin.getId(), "BANIDO").andExpect(status().isConflict());

        criar(UsuarioStatus.BANIDO, TipoUsuario.ADMIN, "MESTRE"); // admin banido não conta
        mockMvc.perform(put("/api/v1/admin/usuarios/{id}/tipo-usuario", admin.getId())
                        .with(como(admin.getEmail()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"novoTipo\":\"USUARIO\"}"))
                .andExpect(status().isConflict());

        criar(UsuarioStatus.ATIVO, TipoUsuario.ADMIN, "MESTRE"); // nem havendo outro admin ativo
        mockMvc.perform(put("/api/v1/admin/usuarios/{id}/tipo-usuario", admin.getId())
                        .with(como(admin.getEmail()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"novoTipo\":\"USUARIO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Administrador não pode remover o próprio acesso"));
    }

    @Test
    @DisplayName("Aprovada como Mestre, cria jogo na mesma sessão")
    void aprovarComoMestre() throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        mockMvc.perform(get("/api/v1/jogos").session(sessao).with(como(pendente.getEmail())))
                .andExpect(status().isForbidden());

        alterarStatus(pendente.getId(), "ATIVO", "MESTRE").andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MESTRE"))
                .andExpect(jsonPath("$.tipoUsuario").value("USUARIO"));

        criarJogo(sessao).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Aprovada sem o papel continua Jogador")
    void aprovarSemPapel() throws Exception {
        alterarStatus(pendente.getId(), "ATIVO").andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("JOGADOR"));

        criarJogo(new MockHttpSession()).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Papel só vale na aprovação: recusar, banir e desbanir com ele dão 409 e nada muda")
    void papelForaDaAprovacao() throws Exception {
        alterarStatus(pendente.getId(), "BANIDO", "MESTRE").andExpect(status().isConflict());
        for (var origem : List.of(UsuarioStatus.BANIDO, UsuarioStatus.ATIVO)) {
            Usuario conta = criar(origem, TipoUsuario.USUARIO, "JOGADOR");
            alterarStatus(conta.getId(), "ATIVO", "MESTRE").andExpect(status().isConflict());
            Usuario depois = usuarioRepository.findById(conta.getId()).orElseThrow();
            assertThat(depois.getStatus()).isEqualTo(origem);
            assertThat(depois.getRole()).isEqualTo("JOGADOR");
        }
    }

    @Test
    @DisplayName("Papel ADMIN é recusado e quem não é administrador não aprova")
    void papelNaoCriaAdminNemAbreAcesso() throws Exception {
        alterarStatus(pendente.getId(), "ATIVO", "ADMIN").andExpect(status().isBadRequest());

        Usuario mestre = criar(UsuarioStatus.ATIVO, TipoUsuario.USUARIO, "MESTRE");
        mockMvc.perform(put("/api/v1/admin/usuarios/{id}/status", pendente.getId())
                        .with(como(mestre.getEmail())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ATIVO\",\"novaRole\":\"MESTRE\"}"))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions criarJogo(MockHttpSession sessao) throws Exception {
        return mockMvc.perform(post("/api/v1/jogos").session(sessao).with(como(pendente.getEmail()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Mesa nova\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions alterarStatus(Long id, String novo, String papel)
            throws Exception {
        return mockMvc.perform(put("/api/v1/admin/usuarios/{id}/status", id)
                .with(como(admin.getEmail())).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + novo + "\",\"novaRole\":\"" + papel + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions alterarStatus(Long id, String novo) throws Exception {
        return mockMvc.perform(put("/api/v1/admin/usuarios/{id}/status", id)
                .with(como(admin.getEmail()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + novo + "\"}"));
    }
}
