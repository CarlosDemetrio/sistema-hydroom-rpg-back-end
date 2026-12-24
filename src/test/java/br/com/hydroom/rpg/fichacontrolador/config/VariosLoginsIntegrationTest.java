package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Entrar em outro aparelho. O login passa pelo fluxo OAuth2 de verdade (só o Google é simulado),
 * porque é nele que o controle de sessões simultâneas age.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@DisplayName("A mesma pessoa em dois aparelhos")
class VariosLoginsIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private UsuarioRepository usuarioRepository;

    @MockitoBean private CustomOAuth2UserService oauth2UserService;
    @MockitoBean private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient;

    private MockMvc mockMvc;
    private String email;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        email = UUID.randomUUID() + "@test.com";
        usuarioRepository.save(Usuario.builder()
                .nome("Dois Aparelhos").email(email).provider("google").providerId(email).role("JOGADOR").build());

        when(tokenClient.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("token")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(oauth2UserService.loadUser(any())).thenReturn(new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_JOGADOR")), Map.of("email", email), "email"));
    }

    @Test
    @DisplayName("O segundo login não derruba o primeiro")
    void segundoLoginNaoDerrubaOPrimeiro() throws Exception {
        MockHttpSession celular = entrar();
        MockHttpSession computador = entrar();

        esperarLogado(celular);
        esperarLogado(computador);
    }

    @Test
    @DisplayName("Sair num aparelho não encerra o outro, e a sessão encerrada recebe 401")
    void sairNumAparelhoNaoEncerraOOutro() throws Exception {
        MockHttpSession celular = entrar();
        MockHttpSession computador = entrar();

        mockMvc.perform(post("/api/v1/auth/logout").session(celular)).andExpect(status().is2xxSuccessful());

        esperarLogado(computador);
        mockMvc.perform(get("/api/v1/usuarios/me").session(new MockHttpSession()))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpSession entrar() throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        String destino = mockMvc.perform(get("/oauth2/authorization/google").session(sessao))
                .andReturn().getResponse().getRedirectedUrl();
        String state = URLDecoder.decode(
                UriComponentsBuilder.fromUriString(destino).build().getQueryParams().getFirst("state"),
                StandardCharsets.UTF_8);
        mockMvc.perform(get("/login/oauth2/code/google").session(sessao).param("code", "codigo").param("state", state))
                .andExpect(status().is3xxRedirection());
        return sessao;
    }

    private void esperarLogado(MockHttpSession sessao) throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me").session(sessao))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.email").value(email));
    }
}
