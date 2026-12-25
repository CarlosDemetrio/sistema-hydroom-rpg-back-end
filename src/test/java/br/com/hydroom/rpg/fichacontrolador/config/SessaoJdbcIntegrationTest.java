package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2LoginAuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;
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
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * A sessão fica no banco, para sobreviver à troca ou ao sono do servidor. Usa porta de verdade,
 * porque o cookie e o filtro de sessão só existem no servidor.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Sessão guardada no banco")
class SessaoJdbcIntegrationTest {

    private static final long TRINTA_DIAS = 30L * 24 * 60 * 60;

    @LocalServerPort private int porta;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ClientRegistrationRepository registros;
    @Value("${app.frontend.url}") private String telas;
    @Value("${spring.security.oauth2.client.registration.google.client-secret}") private String segredo;

    @MockitoBean private CustomOAuth2UserService oauth2UserService;
    @MockitoBean private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient;

    private final HttpClient http = HttpClient.newHttpClient();
    private String email;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from spring_session");
        email = UUID.randomUUID() + "@test.com";
        usuarioRepository.save(Usuario.builder()
                .nome("Sessao Banco").email(email).provider("google").providerId(email).role("JOGADOR").build());

        when(tokenClient.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("token")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(oauth2UserService.loadUser(any())).thenReturn(new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_JOGADOR")), Map.of("email", email), "email"));
    }

    @Test
    @DisplayName("O login grava a sessão no banco, com cookie de 30 dias, e ela vale para as próximas chamadas")
    void loginGravaSessaoNoBanco() throws Exception {
        HttpResponse<String> login = entrar();

        String cookie = cookieDeSessao(login);
        assertThat(cookie).contains("Max-Age=" + TRINTA_DIAS).contains("HttpOnly").contains("SameSite=Lax");

        Long inatividade = jdbc.queryForObject(
                "select max_inactive_interval from spring_session where principal_name = ?", Long.class, email);
        assertThat(inatividade).isEqualTo(TRINTA_DIAS);

        HttpResponse<String> eu = chamar("GET", "/api/v1/usuarios/me", par(cookie));
        assertThat(eu.statusCode()).isEqualTo(200);
        assertThat(eu.body()).contains(email);
    }

    @Test
    @DisplayName("Sair apaga a sessão do banco e o mesmo cookie passa a receber 401")
    void sairApagaSessaoDoBanco() throws Exception {
        String cookie = par(cookieDeSessao(entrar()));

        assertThat(chamar("POST", "/api/v1/auth/logout", cookie).statusCode()).isBetween(200, 299);

        assertThat(jdbc.queryForObject(
                "select count(*) from spring_session where principal_name = ?", Integer.class, email)).isZero();
        assertThat(chamar("GET", "/api/v1/usuarios/me", cookie).statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("Quem é banido com a sessão aberta recebe 401 e perde a sessão")
    void banidoPerdeASessaoAberta() throws Exception {
        String cookie = par(cookieDeSessao(entrar()));
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
        usuario.setStatus(UsuarioStatus.BANIDO);
        usuarioRepository.save(usuario);

        HttpResponse<String> recusa = chamar("GET", "/api/v1/usuarios/me", cookie);

        assertThat(recusa.statusCode()).isEqualTo(401);
        assertThat(recusa.body()).contains("\"codigo\":\"CONTA_BANIDA\"", "\"status\":401",
                "\"message\":\"Sua conta foi bloqueada pelo administrador.\"", "\"path\":\"/api/v1/usuarios/me\"");
        assertThat(jdbc.queryForObject(
                "select count(*) from spring_session where principal_name = ?", Integer.class, email)).isZero();
        // A sessão acabou: a chamada seguinte é um 401 comum, como o de sessão vencida
        HttpResponse<String> depois = chamar("GET", "/api/v1/usuarios/me", cookie);
        assertThat(depois.statusCode()).isEqualTo(401);
        assertThat(depois.body()).doesNotContain("CONTA_BANIDA");
    }

    @Test
    @DisplayName("O canal de eventos recusa o banido sem encerrar a sessão: o código fica para o pedido comum")
    void canalDeEventosNaoConsomeOCodigoDoBanido() throws Exception {
        String cookie = par(cookieDeSessao(entrar()));
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
        usuario.setStatus(UsuarioStatus.BANIDO);
        usuarioRepository.save(usuario);

        // O EventSource não lê o corpo, e reconecta antes de qualquer outra chamada
        assertThat(chamar("GET", "/api/v1/eventos", cookie).statusCode()).isEqualTo(401);
        assertThat(chamar("GET", "/api/v1/eventos", cookie).statusCode()).isEqualTo(401);

        assertThat(chamar("GET", "/api/v1/usuarios/me", cookie).body()).contains("CONTA_BANIDA");
    }

    @Test
    @DisplayName("Sessão que não se consegue ler vira sessão sem login, e dá para entrar de novo")
    void sessaoEstragadaNaoTravaNinguem() throws Exception {
        String cookie = par(cookieDeSessao(entrar()));
        jdbc.update("""
                update spring_session_attributes set attribute_bytes = ?
                where session_primary_id in (select primary_id from spring_session where principal_name = ?)""",
                new byte[]{1, 2, 3}, email);

        assertThat(chamar("GET", "/api/v1/usuarios/me", cookie).statusCode()).isEqualTo(401);
        assertThat(chamar("GET", "/oauth2/authorization/google", cookie).statusCode()).isEqualTo(302);

        String novo = par(cookieDeSessao(entrar(cookie)));
        assertThat(chamar("GET", "/api/v1/usuarios/me", novo).statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Login normal leva à tela, e o segredo do Google não vai para a sessão em nenhum momento")
    void loginNormalNaoGravaOSegredo() throws Exception {
        HttpResponse<String> inicio = chamar("GET", "/oauth2/authorization/google", null);
        assertThat(sessaoComOSegredo()).isZero();

        HttpResponse<String> volta = voltarDoGoogle(inicio, par(cookieDeSessao(inicio)));

        assertThat(volta.headers().firstValue("Location")).hasValue(telas);
        assertThat(sessaoComOSegredo()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"user_banned,conta_banida", "email_nao_verificado,true", "qualquer_outra,true"})
    @DisplayName("Login recusado só distingue a conta banida, sem guardar a exceção nem o segredo")
    void loginRecusadoNaoGuardaAExcecao(String codigo, String noEndereco) throws Exception {
        ClientRegistration google = registros.findByRegistrationId("google");
        OAuth2AuthenticationException recusa = new OAuth2AuthenticationException(new OAuth2Error(codigo, "texto que não vai no endereço", null));
        recusa.setAuthenticationRequest(new OAuth2LoginAuthenticationToken(google,
                new OAuth2AuthorizationExchange(
                        OAuth2AuthorizationRequest.authorizationCode().authorizationUri("https://a.example")
                                .clientId(google.getClientId()).state("s").redirectUri("https://b.example").build(),
                        OAuth2AuthorizationResponse.success("codigo").redirectUri("https://b.example").state("s").build())));
        when(oauth2UserService.loadUser(any())).thenThrow(recusa);
        HttpResponse<String> inicio = chamar("GET", "/oauth2/authorization/google", null);

        HttpResponse<String> volta = voltarDoGoogle(inicio, par(cookieDeSessao(inicio)));

        assertThat(volta.headers().firstValue("Location")).hasValue(telas + "/login?error=" + noEndereco);
        assertThat(jdbc.queryForObject("select count(*) from spring_session_attributes "
                + "where attribute_name = 'SPRING_SECURITY_LAST_EXCEPTION'", Integer.class)).isZero();
        assertThat(sessaoComOSegredo()).isZero();
    }

    @Test
    @DisplayName("Chamada sem login recebe 401 sem criar sessão no banco nem cookie")
    void semLoginNaoCriaSessao() throws Exception {
        int antes = sessoes();

        HttpResponse<String> resposta = chamar("GET", "/api/v1/usuarios/me", null);

        assertThat(resposta.statusCode()).isEqualTo(401);
        assertThat(resposta.headers().allValues("Set-Cookie")).noneMatch(c -> c.startsWith("SESSIONID="));
        assertThat(sessoes()).isEqualTo(antes);
    }

    /*
     * Os arquivos em sessao-boot-4.0 são bytes gravados no banco por um servidor com Spring Boot 4.0.11.
     * Se uma versão nova não os ler, publicar desloga todo mundo. Não os gere de novo com a versão nova.
     */

    @Test
    @DisplayName("Quem entrou no Spring Boot 4.0 continua logado depois da troca de versão")
    void sessaoGravadaPelaVersaoAnteriorContinuaValendo() throws Exception {
        String antigo = "jogador@qa.local.test";
        usuarioRepository.save(Usuario.builder()
                .nome("Sessao Antiga").email(antigo).provider("google").providerId(antigo).role("JOGADOR").build());
        String cookie = gravarSessaoAntiga("contexto-logado", "SPRING_SECURITY_CONTEXT", antigo);

        HttpResponse<String> eu = chamar("GET", "/api/v1/usuarios/me", cookie);

        assertThat(eu.statusCode()).isEqualTo(200);
        assertThat(eu.body()).contains(antigo);
    }

    @Test
    @DisplayName("Login começado no Spring Boot 4.0 termina na versão nova")
    void loginComecadoNaVersaoAnteriorTermina() throws Exception {
        String cookie = gravarSessaoAntiga("login-em-andamento",
                "org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository"
                        + ".AUTHORIZATION_REQUEST", null);

        HttpResponse<String> volta = chamar("GET", "/login/oauth2/code/google?code=codigo&state="
                + java.net.URLEncoder.encode("ReUKDTg82r-fMYwdhAfUB58-RGWlB95U03ptIFPyx7o=", StandardCharsets.UTF_8), cookie);

        assertThat(volta.headers().firstValue("Location")).hasValue(telas);
        assertThat(chamar("GET", "/api/v1/usuarios/me", par(cookieDeSessao(volta))).statusCode()).isEqualTo(200);
    }

    /** Grava a sessão como o servidor antigo a deixou e devolve o cookie do navegador. */
    private String gravarSessaoAntiga(String arquivo, String atributo, String principal) throws IOException {
        byte[] bytes;
        try (var entrada = getClass().getResourceAsStream("/sessao-boot-4.0/" + arquivo + ".b64")) {
            bytes = Base64.getMimeDecoder().decode(entrada.readAllBytes());
        }
        String primaria = UUID.randomUUID().toString();
        String id = UUID.randomUUID().toString();
        long agora = System.currentTimeMillis();
        jdbc.update("insert into spring_session (primary_id, session_id, creation_time, last_access_time, "
                        + "max_inactive_interval, expiry_time, principal_name) values (?, ?, ?, ?, ?, ?, ?)",
                primaria, id, agora, agora, TRINTA_DIAS, agora + TRINTA_DIAS * 1000, principal);
        jdbc.update("insert into spring_session_attributes (session_primary_id, attribute_name, attribute_bytes) "
                + "values (?, ?, ?)", primaria, atributo, bytes);
        return "SESSIONID=" + Base64.getEncoder().encodeToString(id.getBytes(StandardCharsets.UTF_8));
    }

    private int sessoes() {
        return jdbc.queryForObject("select count(*) from spring_session", Integer.class);
    }

    /** Quantos atributos gravados têm o segredo do cliente nos bytes. */
    private long sessaoComOSegredo() {
        return jdbc.query("select attribute_bytes from spring_session_attributes",
                        (linha, i) -> new String(linha.getBytes(1), StandardCharsets.ISO_8859_1))
                .stream().filter(bytes -> bytes.contains(segredo)).count();
    }

    private HttpResponse<String> voltarDoGoogle(HttpResponse<String> inicio, String cookie)
            throws IOException, InterruptedException {
        String state = URLDecoder.decode(UriComponentsBuilder
                        .fromUriString(inicio.headers().firstValue("Location").orElseThrow())
                        .build().getQueryParams().getFirst("state"), StandardCharsets.UTF_8);
        return chamar("GET", "/login/oauth2/code/google?code=codigo&state="
                + java.net.URLEncoder.encode(state, StandardCharsets.UTF_8), cookie);
    }

    private HttpResponse<String> entrar() throws IOException, InterruptedException {
        return entrar(null);
    }

    private HttpResponse<String> entrar(String cookieAtual) throws IOException, InterruptedException {
        HttpResponse<String> inicio = chamar("GET", "/oauth2/authorization/google", cookieAtual);
        String destino = inicio.headers().firstValue("Location").orElseThrow();
        String state = URLDecoder.decode(
                UriComponentsBuilder.fromUriString(destino).build().getQueryParams().getFirst("state"),
                StandardCharsets.UTF_8);
        HttpResponse<String> volta = chamar("GET",
                "/login/oauth2/code/google?code=codigo&state=" + java.net.URLEncoder.encode(state, StandardCharsets.UTF_8),
                cookieAtual != null ? cookieAtual : par(cookieDeSessao(inicio)));
        assertThat(volta.statusCode()).isEqualTo(302);
        return volta;
    }

    private HttpResponse<String> chamar(String metodo, String caminho, String cookie)
            throws IOException, InterruptedException {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .method(metodo, HttpRequest.BodyPublishers.noBody());
        if (cookie != null) {
            pedido.header("Cookie", cookie);
        }
        return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String cookieDeSessao(HttpResponse<?> resposta) {
        return resposta.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSIONID="))
                .findFirst().orElseThrow();
    }

    private static String par(String setCookie) {
        return setCookie.split(";", 2)[0];
    }
}
