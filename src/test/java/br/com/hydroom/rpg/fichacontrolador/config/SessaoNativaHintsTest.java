package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.TypeHint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.ClassUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Na imagem nativa, classe que não foi registrada não vai para a sessão, e ninguém entra. Aqui o login
 * é o de verdade (só o Google é falso) e cada classe gravada no banco precisa estar em
 * {@link NativeHintsRegistrar}. Se este teste falhar, acrescente lá as classes que ele apontar.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Imagem nativa: o que vai para a sessão está registrado")
class SessaoNativaHintsTest {

    private static final HttpServer GOOGLE = googleFalso();
    private static volatile String email;
    private static volatile int statusDoToken = 200;
    private static volatile int statusDoPerfil = 200;

    @LocalServerPort private int porta;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();
    private final Set<String> gravadas = new TreeSet<>();

    @DynamicPropertySource
    static void enderecosDoGoogle(DynamicPropertyRegistry registro) {
        String base = "http://127.0.0.1:" + GOOGLE.getAddress().getPort();
        registro.add("spring.security.oauth2.client.provider.google.token-uri", () -> base + "/token");
        registro.add("spring.security.oauth2.client.provider.google.user-info-uri", () -> base + "/userinfo");
    }

    @AfterAll
    static void desligar() {
        GOOGLE.stop(0);
    }

    @Test
    @DisplayName("Pedido sem login, ida ao Google, login, troca de papel e logins recusados")
    void tudoQueVaiParaASessaoEstaRegistrado() throws Exception {
        email = UUID.randomUUID() + "@test.com";

        // pedido sem login com cookie, cabeçalhos e parâmetros: vira "pedido salvo"
        chamar("/api/v1/usuarios/me?pagina=1", "outro=valor");

        // login inteiro
        String cookie = entrar("code=codigo");
        assertThat(chamar("/api/v1/usuarios/me", cookie).statusCode()).isEqualTo(200);

        // papel trocado com a pessoa logada: o filtro monta o contexto de novo
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
        usuario.setRole("MESTRE");
        usuarioRepository.save(usuario);
        chamar("/api/v1/usuarios/me", cookie);

        // logins recusados guardam a exceção na sessão
        entrar("error=access_denied");
        statusDoToken = 400;
        entrar("code=codigo");
        statusDoToken = 500;
        entrar("code=codigo");
        statusDoToken = 200;
        statusDoPerfil = 500;
        entrar("code=codigo");
        statusDoPerfil = 200;
        usuario.setStatus(UsuarioStatus.BANIDO);
        usuarioRepository.save(usuario);
        entrar("code=codigo");

        assertThat(gravadas).contains(
                "org.springframework.security.core.context.SecurityContextImpl",
                "org.springframework.security.web.savedrequest.DefaultSavedRequest",
                "org.springframework.security.oauth2.core.OAuth2AuthenticationException");

        assertThat(gravadas.stream().map(SessaoNativaHintsTest::comoNoRegistro))
                .as("classes gravadas na sessão sem registro em NativeHintsRegistrar")
                .isSubsetOf(registradas());
    }

    private static Set<String> registradas() {
        RuntimeHints hints = new RuntimeHints();
        new NativeHintsRegistrar().registerHints(hints, SessaoNativaHintsTest.class.getClassLoader());
        return hints.reflection().typeHints()
                .filter(TypeHint::hasJavaSerialization)
                .map(tipo -> tipo.getType().getName().replace('$', '.'))
                .collect(Collectors.toSet());
    }

    /** O registro escreve vetor como {@code Tipo[]} e classe interna com ponto ou cifrão. */
    private static String comoNoRegistro(String nome) {
        return nome.startsWith("[")
                ? ClassUtils.resolveClassName(nome, null).getCanonicalName().replace('$', '.')
                : nome.replace('$', '.');
    }

    private String entrar(String retorno) throws Exception {
        HttpResponse<String> ida = chamar("/oauth2/authorization/google", null);
        String cookie = cookie(ida);
        String state = URLDecoder.decode(
                ida.headers().firstValue("Location").orElseThrow().replaceAll(".*[?&]state=([^&]+).*", "$1"),
                StandardCharsets.UTF_8);
        HttpResponse<String> volta = chamar("/login/oauth2/code/google?" + retorno
                + "&state=" + URLEncoder.encode(state, StandardCharsets.UTF_8), cookie);
        assertThat(volta.statusCode()).isEqualTo(302);
        return volta.headers().allValues("Set-Cookie").stream().anyMatch(c -> c.startsWith("SESSIONID="))
                ? cookie(volta) : cookie;
    }

    /** Chama e anota as classes de tudo o que estiver gravado na sessão depois da chamada. */
    private HttpResponse<String> chamar(String caminho, String cookie) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Accept-Language", "pt-BR,en;q=0.5");
        if (cookie != null) {
            pedido.header("Cookie", cookie);
        }
        HttpResponse<String> resposta = http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
        for (byte[] bytes : jdbc.query("select attribute_bytes from spring_session_attributes",
                (linha, i) -> linha.getBytes(1))) {
            anotarClasses(bytes);
        }
        return resposta;
    }

    private void anotarClasses(byte[] bytes) throws IOException, ClassNotFoundException {
        try (ObjectInputStream leitura = new ObjectInputStream(new ByteArrayInputStream(bytes)) {
            @Override
            protected Class<?> resolveClass(ObjectStreamClass descricao) throws IOException, ClassNotFoundException {
                Class<?> classe = super.resolveClass(descricao);
                gravadas.add(classe.getName());
                return classe;
            }
        }) {
            leitura.readObject();
        }
    }

    private static String cookie(HttpResponse<?> resposta) {
        return resposta.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("SESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];
    }

    private static HttpServer googleFalso() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/token", troca -> responder(troca, statusDoToken, statusDoToken == 200
                    ? "{\"access_token\":\"falso\",\"token_type\":\"Bearer\",\"expires_in\":3600,\"scope\":\"profile email\"}"
                    : "{\"error\":\"invalid_grant\"}"));
            servidor.createContext("/userinfo", troca -> responder(troca, statusDoPerfil,
                    "{\"sub\":\"" + email + "\",\"email\":\"" + email + "\",\"name\":\"Pessoa\"}"));
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void responder(com.sun.net.httpserver.HttpExchange troca, int status, String corpo)
            throws IOException {
        byte[] dados = corpo.getBytes(StandardCharsets.UTF_8);
        troca.getRequestBody().readAllBytes();
        troca.getResponseHeaders().add("Content-Type", "application/json");
        troca.sendResponseHeaders(status, dados.length);
        troca.getResponseBody().write(dados);
        troca.close();
    }
}
