package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração para UsuarioAdminController.
 *
 * <p>Usa @SpringBootTest + MockMvc manual com springSecurity() para testar a camada HTTP completa,
 * incluindo filtros de segurança e hierarquia de roles.</p>
 *
 * <p>Nota sobre @WithMockUser: o principal gerado é UsernamePasswordAuthenticationToken
 * cujo getName() retorna o username configurado. O controller trata este caso via fallback
 * em resolverEmail(), retornando principal.getName().</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@DisplayName("UsuarioAdminController - Testes de Integração")
class UsuarioAdminControllerIntegrationTest {

    private static final String BASE_URL = "/api/v1/admin/usuarios";
    private static final AtomicInteger COUNTER = new AtomicInteger(1);

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private MockMvc mockMvc;
    private Usuario admin;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        usuarioRepository.deleteAll();

        int n = COUNTER.getAndIncrement();

        admin = usuarioRepository.save(Usuario.builder()
                .nome("Admin Teste " + n)
                .email("admin" + n + "@test.com")
                .provider("google")
                .providerId("google-admin-" + n)
                .role("MESTRE")
                .tipoUsuario(TipoUsuario.ADMIN)
                .status(UsuarioStatus.ATIVO)
                .build());

        usuario = usuarioRepository.save(Usuario.builder()
                .nome("Usuario Comum " + n)
                .email("usuario" + n + "@test.com")
                .provider("google")
                .providerId("google-usuario-" + n)
                .role("JOGADOR")
                .tipoUsuario(TipoUsuario.USUARIO)
                .status(UsuarioStatus.ATIVO)
                .build());
    }

    // =========================================================
    // TESTES: GET /admin/usuarios
    // =========================================================

    @Test
    @DisplayName("GET /admin/usuarios com ADMIN deve retornar 200")
    @WithMockUser(roles = "ADMIN")
    void listarComAdminDeveRetornar200() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("GET /admin/usuarios com MESTRE deve retornar 403")
    @WithMockUser(roles = "MESTRE")
    void listarComMestreDeveRetornar403() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TESTES: PUT /{id}/tipo-usuario
    // =========================================================

    @Test
    @DisplayName("PUT /{id}/tipo-usuario promovendo USUARIO para ADMIN deve retornar 200 com tipoUsuario=ADMIN e role=MESTRE")
    @WithMockUser(roles = "ADMIN")
    void promoverParaAdminDeveRetornar200ComRoleMestre() throws Exception {
        var body = Map.of("novoTipo", "ADMIN");

        mockMvc.perform(put(BASE_URL + "/" + usuario.getId() + "/tipo-usuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoUsuario", is("ADMIN")))
                .andExpect(jsonPath("$.role", is("MESTRE")));
    }

    @Test
    @DisplayName("PUT /{id}/tipo-usuario rebaixando único ADMIN deve retornar 409")
    @WithMockUser(roles = "ADMIN")
    void rebaixarUnicoAdminDeveRetornar409() throws Exception {
        // Há apenas um admin no banco (o criado no setUp)
        var body = Map.of("novoTipo", "USUARIO", "novaRole", "JOGADOR");

        mockMvc.perform(put(BASE_URL + "/" + admin.getId() + "/tipo-usuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict());
    }

    // =========================================================
    // TESTES: PUT /{id}/status
    // =========================================================

    @Test
    @DisplayName("PUT /{id}/status banindo usuário deve retornar 200 com status=BANIDO")
    @WithMockUser(username = "admin-status@test.com", roles = "ADMIN")
    void banirUsuarioDeveRetornar200() throws Exception {
        // Cria admin separado cujo email casa com o username do principal mock
        int n = COUNTER.getAndIncrement();
        usuarioRepository.save(Usuario.builder()
                .nome("Admin Status " + n)
                .email("admin-status@test.com")
                .provider("google")
                .providerId("google-admin-status-" + n)
                .role("MESTRE")
                .tipoUsuario(TipoUsuario.ADMIN)
                .status(UsuarioStatus.ATIVO)
                .build());

        var body = Map.of("status", "BANIDO");

        mockMvc.perform(put(BASE_URL + "/" + usuario.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("BANIDO")));
    }

    @Test
    @DisplayName("PUT /{id}/status ADMIN tentando banir a si mesmo deve retornar 409")
    @WithMockUser(username = "admin-self@test.com", roles = "ADMIN")
    void adminBanirASiMesmoDeveRetornar409() throws Exception {
        // Cria admin cujo email casa exatamente com o username do principal mock
        int n = COUNTER.getAndIncrement();
        Usuario adminSelf = usuarioRepository.save(Usuario.builder()
                .nome("Admin Self " + n)
                .email("admin-self@test.com")
                .provider("google")
                .providerId("google-admin-self-" + n)
                .role("MESTRE")
                .tipoUsuario(TipoUsuario.ADMIN)
                .status(UsuarioStatus.ATIVO)
                .build());

        var body = Map.of("status", "BANIDO");

        mockMvc.perform(put(BASE_URL + "/" + adminSelf.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("PUT /{id}/status com id inexistente deve retornar 404")
    @WithMockUser(username = "admin-notfound@test.com", roles = "ADMIN")
    void statusIdInexistenteDeveRetornar404() throws Exception {
        // Cria admin cujo email casa com o principal mock (necessário para a busca do adminAtual)
        int n = COUNTER.getAndIncrement();
        usuarioRepository.save(Usuario.builder()
                .nome("Admin Nf " + n)
                .email("admin-notfound@test.com")
                .provider("google")
                .providerId("google-admin-nf-" + n)
                .role("MESTRE")
                .tipoUsuario(TipoUsuario.ADMIN)
                .status(UsuarioStatus.ATIVO)
                .build());

        var body = Map.of("status", "BANIDO");

        mockMvc.perform(put(BASE_URL + "/999999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("ADMIN autenticado por OAuth2 (com RefreshAuthoritiesFilter) lista sem busca e com busca")
    void adminOauthListaSemBusca() throws Exception {
        var login = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .oauth2Login()
                .attributes(a -> a.put("email", admin.getEmail()))
                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"));

        mockMvc.perform(get(BASE_URL).with(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
        mockMvc.perform(get(BASE_URL).param("search", "ADMIN TESTE").with(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email", is(admin.getEmail())));
        mockMvc.perform(get(BASE_URL).param("tipo", "ADMIN").with(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tipoUsuario", is("ADMIN")));
    }
}
