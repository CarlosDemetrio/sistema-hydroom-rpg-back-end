package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/** Porta de verdade: o encaminhamento para o /error é do servidor, o MockMvc não faz. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Erro fora dos controllers não mostra nada de dentro")
class ErroForaDosControllersIntegrationTest {

    private static final String NAVEGADOR = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8";
    private static final String JSON = "application/json";
    private static final String SEGREDO = "SQL insert into usuarios fulano@segredo.test";
    private static final Pattern CODIGO = Pattern.compile("[0-9A-F]{8}");

    @TestConfiguration
    static class FiltroQueFalha {
        @Bean
        FilterRegistrationBean<Filter> filtroQueFalha() {
            var registro = new FilterRegistrationBean<Filter>((pedido, resposta, cadeia) -> {
                if (((HttpServletRequest) pedido).getHeader("X-Falhar") != null) {
                    throw new IllegalStateException(SEGREDO);
                }
                cadeia.doFilter(pedido, resposta);
            });
            // Antes da segurança (-100), que responderia 401 sem chegar aqui
            registro.setOrder(-200);
            return registro;
        }
    }

    @LocalServerPort private int porta;
    @Autowired private Environment ambiente;
    @Value("${app.frontend.url}") private String telas;
    @MockitoBean private CustomOAuth2UserService usuarios;
    @MockitoBean private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokens;
    @MockitoSpyBean private JdbcIndexedSessionRepository sessoes;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    @DisplayName("Filtro, navegador: volta ao login com aviso fixo e código, e o código acha o erro no log")
    void filtroNavegador(CapturedOutput log) throws Exception {
        confereTela(chamar("/qualquer", NAVEGADOR, null, "X-Falhar"), log);
    }

    @ParameterizedTest
    @ValueSource(strings = {JSON, NAVEGADOR})
    @DisplayName("Filtro, sob /api: sempre JSON no formato de sempre, mesmo aberto no navegador")
    void filtroApi(String aceita, CapturedOutput log) throws Exception {
        confereJson(chamar("/api/v1/jogos", aceita, null, "X-Falhar"), "/api/v1/jogos", log);
    }

    @Test
    @DisplayName("Fora de /api, quem pede JSON recebe JSON")
    void filtroJson(CapturedOutput log) throws Exception {
        confereJson(chamar("/qualquer", JSON, null, "X-Falhar"), "/qualquer", log);
    }

    @Test
    @DisplayName("Login com o banco recusando: navegador volta ao login, JSON recebe JSON")
    void login(CapturedOutput log) throws Exception {
        when(tokens.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("t")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(usuarios.loadUser(any())).thenThrow(new DataIntegrityViolationException(SEGREDO));

        confereTela(voltarDoGoogle(NAVEGADOR), log);
        confereTela(voltarDoGoogle("*/*"), log);
        confereJson(voltarDoGoogle(JSON), "/login/oauth2/code/google", log);
    }

    @Test
    @DisplayName("Cookie de sessão e banco parado: o erro nosso aparece, e não a página do Tomcat")
    void sessaoComBancoParado(CapturedOutput log) throws Exception {
        String cookie = cookie(chamar("/oauth2/authorization/google", NAVEGADOR, null, null));
        doThrow(new DataAccessResourceFailureException(SEGREDO)).when(sessoes).findById(any());

        confereTela(chamar("/qualquer", NAVEGADOR, cookie, null), log);
        confereJson(chamar("/api/v1/jogos", JSON, cookie, null), "/api/v1/jogos", log);
    }

    @Test
    @DisplayName("/error aberto direto não vira erro do servidor nem mostra código")
    void erroAbertoDireto() throws Exception {
        HttpResponse<String> resposta = chamar("/error", JSON, null, null);

        assertThat(resposta.statusCode()).isEqualTo(404);
        assertThat(resposta.body()).contains("Recurso não encontrado").doesNotContain("código");
    }

    @Test
    @DisplayName("Página padrão desligada e detalhes nunca incluídos")
    void configuracao() {
        assertThat(ambiente.getProperty("spring.web.error.whitelabel.enabled")).isEqualTo("false");
        assertThat(ambiente.getProperty("spring.web.error.include-exception")).isEqualTo("false");
        for (String item : new String[]{"message", "stacktrace", "binding-errors"}) {
            assertThat(ambiente.getProperty("spring.web.error.include-" + item)).as(item).isEqualTo("never");
        }
    }

    private void confereTela(HttpResponse<String> resposta, CapturedOutput log) {
        assertThat(resposta.statusCode()).isEqualTo(302);
        String destino = resposta.headers().firstValue("Location").orElseThrow();
        assertThat(destino).startsWith(telas + "/login?error=true&codigo=");
        assertThat(resposta.body()).isEmpty();
        confereCodigoNoLog(destino.substring(destino.lastIndexOf('=') + 1), log);
    }

    private void confereJson(HttpResponse<String> resposta, String caminho, CapturedOutput log) {
        assertThat(resposta.statusCode()).isEqualTo(500);
        assertThat(resposta.headers().firstValue("Content-Type").orElseThrow()).startsWith(JSON);
        assertThat(resposta.body()).containsPattern("^\\{\"timestamp\":\"[^\"]+\",\"status\":500,"
                + "\"message\":\"Erro interno do servidor \\(código [0-9A-F]{8}\\)\",\"path\":\"" + caminho + "\"}$");
        var codigo = CODIGO.matcher(resposta.body().substring(resposta.body().indexOf("código")));
        assertThat(codigo.find()).isTrue();
        confereCodigoNoLog(codigo.group(), log);
    }

    private static void confereCodigoNoLog(String codigo, CapturedOutput log) {
        assertThat(codigo).matches(CODIGO);
        assertThat(log.getAll()).contains("[" + codigo + "]").contains(SEGREDO);
    }

    private HttpResponse<String> voltarDoGoogle(String aceita) throws IOException, InterruptedException {
        HttpResponse<String> inicio = chamar("/oauth2/authorization/google", NAVEGADOR, null, null);
        String state = UriComponentsBuilder.fromUriString(inicio.headers().firstValue("Location").orElseThrow())
                .build().getQueryParams().getFirst("state");
        return chamar("/login/oauth2/code/google?code=x&state=" + state, aceita, cookie(inicio), null);
    }

    private HttpResponse<String> chamar(String caminho, String aceita, String cookie, String cabecalho)
            throws IOException, InterruptedException {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Accept", aceita);
        if (cookie != null) {
            pedido.header("Cookie", cookie);
        }
        if (cabecalho != null) {
            pedido.header(cabecalho, "sim");
        }
        return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String cookie(HttpResponse<?> resposta) {
        return resposta.headers().allValues("Set-Cookie").stream().filter(c -> c.startsWith("SESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];
    }
}
