package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Porta de verdade, para a ordem dos filtros ser a do servidor. Cada teste usa o seu endereço. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.forward-headers-strategy=framework", "app.rate-limit.auth.capacity=3",
                "app.rate-limit.auth.refill-duration=PT1H"})
@ActiveProfiles("test")
@DisplayName("Limite de pedidos no login")
class LimiteDoLoginIntegrationTest {

    private static final String INICIO = "/oauth2/authorization/google";

    @LocalServerPort private int porta;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JdbcTemplate jdbc;
    @Value("${app.frontend.url}") private String telas;

    @MockitoBean private CustomOAuth2UserService oauth2UserService;
    @MockitoBean private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    @DisplayName("Passou do teto: volta para a tela de entrada, sem sessão no banco nem cookie")
    void barraOInicio() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(chamar(INICIO, "203.0.113.1", null).headers().firstValue("Location").orElseThrow())
                    .startsWith("https://accounts.google.com/");
        }
        int antes = sessoes();

        var barrado = chamar(INICIO, "203.0.113.1", null);

        assertThat(barrado.statusCode()).isEqualTo(302);
        assertThat(barrado.headers().firstValue("Location")).hasValue(telas + "/login?error=muitas_tentativas");
        assertThat(barrado.headers().allValues("Set-Cookie")).noneMatch(c -> c.startsWith("SESSIONID="));
        assertThat(sessoes()).isEqualTo(antes);
    }

    @Test
    @DisplayName("A volta do Google também é barrada, e não grava nada")
    void barraAVolta() throws Exception {
        for (int i = 0; i < 3; i++) {
            chamar(INICIO, "203.0.113.2", null);
        }
        int antes = sessoes();

        var barrado = chamar("/login/oauth2/code/google?code=x&state=y", "203.0.113.2", null);

        assertThat(barrado.headers().firstValue("Location")).hasValue(telas + "/login?error=muitas_tentativas");
        assertThat(sessoes()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Caminho escrito com %xx não escapa")
    void caminhoCodificado() throws Exception {
        for (int i = 0; i < 3; i++) {
            chamar(INICIO, "203.0.113.3", null);
        }
        assertThat(chamar("/oauth2/%61uthorization/google", "203.0.113.3", null).headers().firstValue("Location"))
                .hasValue(telas + "/login?error=muitas_tentativas");
    }

    @Test
    @DisplayName("Dentro do teto o login termina, e o limite de um endereço não mexe no de outro")
    void loginNormalEEnderecosSeparados() throws Exception {
        for (int i = 0; i < 4; i++) {
            chamar(INICIO, "203.0.113.4", null);
        }
        String email = UUID.randomUUID() + "@test.com";
        usuarios.save(Usuario.builder()
                .nome("Limite").email(email).provider("google").providerId(email).role("JOGADOR").build());
        when(tokenClient.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("token")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(oauth2UserService.loadUser(any())).thenReturn(new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_JOGADOR")), Map.of("email", email), "email"));

        var inicio = chamar(INICIO, "203.0.113.5", null);
        String cookie = inicio.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSIONID=")).findFirst().orElseThrow().split(";")[0];
        String state = URLDecoder.decode(UriComponentsBuilder
                .fromUriString(inicio.headers().firstValue("Location").orElseThrow())
                .build().getQueryParams().getFirst("state"), StandardCharsets.UTF_8);
        var volta = chamar("/login/oauth2/code/google?code=x&state="
                + URLEncoder.encode(state, StandardCharsets.UTF_8), "203.0.113.5", cookie);

        assertThat(volta.headers().firstValue("Location")).hasValue(telas);
    }

    @Test
    @DisplayName("Login esgotado não muda o limite das outras rotas")
    void outrasRotas() throws Exception {
        for (int i = 0; i < 5; i++) {
            chamar(INICIO, "203.0.113.6", null);
        }
        assertThat(chamar("/api/v1/usuarios/me", "203.0.113.6", null).statusCode()).isEqualTo(401);
        assertThat(chamar("/api/public/health", "203.0.113.6", null).statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Com o repasse ligado, trocar X-Real-IP não escapa; o endereço é o que o repasse manda")
    void xRealIpNaoEscapa() throws Exception {
        HttpResponse<String> ultimo = null;
        for (int i = 0; i < 4; i++) {
            ultimo = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + porta + INICIO))
                    .header("X-Forwarded-For", "203.0.113.7").header("X-Real-IP", "198.51.100." + i).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
        assertThat(ultimo.headers().firstValue("Location")).hasValue(telas + "/login?error=muitas_tentativas");
    }

    private int sessoes() {
        return jdbc.queryForObject("select count(*) from spring_session", Integer.class);
    }

    private HttpResponse<String> chamar(String caminho, String de, String cookie)
            throws IOException, InterruptedException {
        var pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("X-Forwarded-For", de);
        if (cookie != null) {
            pedido.header("Cookie", cookie);
        }
        return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }
}
