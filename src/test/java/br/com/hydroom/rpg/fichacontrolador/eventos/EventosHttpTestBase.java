package br.com.hydroom.rpg.fichacontrolador.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Porta de verdade, login de verdade (provedor simulado) e banco próprio: os testes gravam,
 * porque sem commit nenhum evento sai.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:eventos;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        // O pool de produção: canal que segurasse conexão travaria tudo no terceiro aparelho
        "spring.datasource.hikari.maximum-pool-size=3",
        "spring.datasource.hikari.connection-timeout=5000",
        // Todos os logins saem de 127.0.0.1; o limite tem teste próprio
        "app.rate-limit.auth.capacity=5000"})
@ActiveProfiles("test")
abstract class EventosHttpTestBase {

    @LocalServerPort protected int porta;
    @Autowired protected UsuarioRepository usuarioRepository;
    @Autowired protected JogoRepository jogoRepository;
    @Autowired protected JogoParticipanteRepository participanteRepository;
    @Autowired protected FichaRepository fichaRepository;

    @MockitoBean private CustomOAuth2UserService oauth2UserService;
    @MockitoBean private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient;

    protected final HttpClient http = HttpClient.newHttpClient();

    protected Usuario usuario(String nome) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role("JOGADOR").build());
    }

    protected Jogo jogo() {
        return jogoRepository.save(Jogo.builder().nome("Eventos " + UUID.randomUUID()).build());
    }

    protected void participa(Jogo jogo, Usuario usuario, RoleJogo role, StatusParticipante status) {
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(usuario).role(role).status(status).build());
    }

    protected Ficha ficha(Jogo jogo, Usuario dono, boolean npc) {
        return fichaRepository.save(Ficha.builder()
                .jogo(jogo).nome("Personagem " + UUID.randomUUID())
                .jogadorId(dono == null ? null : dono.getId()).isNpc(npc).build());
    }

    /** Faz o login e devolve o cookie de sessão. */
    protected String entrar(Usuario usuario) throws Exception {
        when(tokenClient.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("token")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(oauth2UserService.loadUser(any())).thenReturn(new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_JOGADOR")), Map.of("email", usuario.getEmail()), "email"));

        HttpResponse<String> inicio = chamar("/oauth2/authorization/google", null);
        String state = URLDecoder.decode(
                inicio.headers().firstValue("Location").orElseThrow().replaceAll(".*[?&]state=([^&]*).*", "$1"),
                StandardCharsets.UTF_8);
        HttpResponse<String> fim = chamar(
                "/login/oauth2/code/google?code=abc&state=" + state.replace("=", "%3D"), cookie(inicio));
        return cookie(fim);
    }

    private static String cookie(HttpResponse<?> resposta) {
        return resposta.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSIONID="))
                .findFirst().orElseThrow().split(";")[0];
    }

    protected HttpResponse<String> chamar(String caminho, String cookie) throws Exception {
        return http.send(requisicao(caminho, cookie).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder requisicao(String caminho, String cookie) {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .timeout(Duration.ofSeconds(20));
        if (cookie != null) {
            requisicao.header("Cookie", cookie);
        }
        return requisicao;
    }

    /** Abre o canal e só devolve depois do primeiro pulso, já registrado no servidor. */
    protected Canal abrirCanal(Usuario usuario) throws Exception {
        return abrirCanal(entrar(usuario));
    }

    protected int sair(String cookie) throws Exception {
        return http.send(requisicao("/api/v1/auth/logout", cookie)
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    protected Canal abrirCanal(String cookie) throws Exception {
        HttpResponse<InputStream> resposta = http.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/v1/eventos"))
                        .header("Cookie", cookie).build(),
                HttpResponse.BodyHandlers.ofInputStream());
        Canal canal = new Canal(resposta);
        org.assertj.core.api.Assertions.assertThat(canal.proximo()).contains("\"tipo\":\"pulso\"");
        return canal;
    }

    protected static final class Canal implements AutoCloseable {
        final HttpResponse<InputStream> resposta;
        private final CountDownLatch fim = new CountDownLatch(1);
        private final BlockingQueue<String> eventos = new LinkedBlockingQueue<>();

        private Canal(HttpResponse<InputStream> resposta) {
            this.resposta = resposta;
            Thread.ofVirtual().start(() -> {
                try (var leitor = new BufferedReader(
                        new InputStreamReader(resposta.body(), StandardCharsets.UTF_8))) {
                    leitor.lines().filter(l -> l.startsWith("data:")).forEach(l -> eventos.add(l.substring(5)));
                } catch (IOException | java.io.UncheckedIOException fechado) {
                    // canal fechado pelo teste
                } finally {
                    fim.countDown();
                }
            });
        }

        /** Próximo evento, ou {@code null} se nada chegar. */
        String proximo() throws InterruptedException {
            return eventos.poll(5, TimeUnit.SECONDS);
        }

        /** Espera curta, para afirmar que nada veio. */
        String proximoSeChegar() throws InterruptedException {
            return eventos.poll(500, TimeUnit.MILLISECONDS);
        }

        /** O servidor encerrou o fluxo? */
        boolean encerrou() throws InterruptedException {
            return encerrou(5);
        }

        boolean encerrou(int segundos) throws InterruptedException {
            return fim.await(segundos, TimeUnit.SECONDS);
        }

        @Override
        public void close() throws IOException {
            resposta.body().close();
        }
    }
}
