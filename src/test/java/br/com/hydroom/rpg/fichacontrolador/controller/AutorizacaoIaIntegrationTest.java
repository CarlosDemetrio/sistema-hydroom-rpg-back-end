package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import br.com.hydroom.rpg.fichacontrolador.service.ia.LimpezaDasAutorizacoes;
import br.com.hydroom.rpg.fichacontrolador.service.ia.PropostaTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Blob;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Por HTTP, do registro ao /mcp: o caminho de um cliente que só recebeu o endereço. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.address=127.0.0.1")
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Conectar uma IA com o login do site")
class AutorizacaoIaIntegrationTest extends PropostaTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String SITE = "http://localhost:4201";
    private static final String RECURSO = SITE + "/mcp";
    private static final String VOLTA = "https://ia.example/volta";
    private static final String VERIFICADOR = "v".repeat(64);

    @LocalServerPort private int porta;
    @Autowired private ConexaoIaService conexoes;
    @Autowired private RateLimitConfig limites;
    @Autowired private LimpezaDasAutorizacoes limpeza;
    @Autowired private SessionRepository<? extends Session> sessoes;
    @MockitoBean private CustomOAuth2UserService google;
    @MockitoBean private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenDoGoogle;

    private final HttpClient http = HttpClient.newHttpClient();
    private String cookie;

    @BeforeEach
    void ligar() {
        limites.clearCache();
        conexoes.definirLigada(true);
        cookie = sessaoDe(sessoes, mestre);
    }

    @AfterEach
    void apagar() {
        for (String tabela : List.of("oauth2_authorization", "oauth2_registered_client", "conexoes_ia", "configuracao_ia")) {
            jdbc.update("DELETE FROM " + tabela);
        }
    }

    // ===== O CAMINHO INTEIRO =====

    @Test
    @DisplayName("Registra sozinho, entra, escolhe o jogo A: o token só alcança o A; revogada, 401 e invalid_grant")
    void caminhoInteiro() throws Exception {
        Long outro = novoJogo();
        jdbc.update("UPDATE jogos SET nome = 'Jogo A' WHERE id = ?", jogoId);
        jdbc.update("UPDATE jogos SET nome = 'Jogo B' WHERE id = ?", outro);
        String cliente = registrar("Claude", VOLTA);

        Tokens tokens = conectar(cliente, jogoId, "PROPOR");

        String jogo = chamar(tokens.acesso(), "explicar_jogo");
        assertThat(jogo).contains("Jogo A").doesNotContain("Jogo B");
        assertThat(chamar(tokens.acesso(), "propor_desfazer")).contains("Não há proposta aplicada");
        Map<String, Object> conexao = jdbc.queryForMap("SELECT * FROM conexoes_ia");
        assertThat(conexao).containsEntry("nome", "Claude").containsEntry("tipo", "OAUTH").containsEntry("nivel", "PROPOR")
                .containsEntry("cliente_id", cliente).containsEntry("jogo_id", jogoId).containsEntry("usuario_id", mestre.getId());

        Tokens novos = Tokens.de(renovar(cliente, tokens.renovacao(), 200));
        assertThat(mcp(novos.acesso())).isEqualTo(200);
        assertThat(mcp(tokens.acesso())).isEqualTo(401);

        conexoes.revogar((Long) conexao.get("id"));
        assertThat(mcp(novos.acesso())).isEqualTo(401);
        assertThat(renovar(cliente, novos.renovacao(), 400).path("error").asString()).isEqualTo("invalid_grant");
        assertThat(contar("oauth2_authorization")).isZero();
    }

    @Test
    @DisplayName("Sem sessão: passa pelo Google e volta para o mesmo pedido; o login comum continua indo para o site")
    void entradaPeloGoogle() throws Exception {
        String pedido = enderecoDoPedido(registrar("Claude", VOLTA), Map.of());

        HttpResponse<String> semSessao = buscar(pedido, null);
        assertThat(local(semSessao)).endsWith("/oauth2/authorization/google");
        HttpResponse<String> volta = entrarPeloGoogle(cookieDe(semSessao));
        assertThat(local(volta)).isEqualTo(uri(pedido).toString());
        assertThat(local(buscar(local(volta), cookieDe(volta)))).startsWith(SITE + "/ia/autorizar?");

        assertThat(local(entrarPeloGoogle(null))).isEqualTo(SITE);
    }

    @Test
    @DisplayName("Depois de o Google falhar, o login seguinte na mesma sessão vai para o site, não para a autorização antiga")
    void falhaDoGoogleEsqueceOPedido() throws Exception {
        HttpResponse<String> semSessao = buscar(enderecoDoPedido(registrar("Claude", VOLTA), Map.of()), null);
        String sessao = cookieDe(semSessao);
        HttpResponse<String> inicio = buscar("/oauth2/authorization/google", sessao);
        HttpResponse<String> negado = buscar("/login/oauth2/code/google?" + codificar(Map.of("error", "access_denied",
                "state", parametro(local(inicio), "state"))), sessao);
        assertThat(local(negado)).isEqualTo(SITE + "/login?error=true");

        assertThat(local(entrarPeloGoogle(sessao))).isEqualTo(SITE);
    }

    @Test
    @DisplayName("O endereço guardado para depois do login é sempre o nosso")
    void voltaNuncaSaiDoSite() throws Exception {
        for (String consulta : List.of("?x=https://mal.example", "?//mal.example/", "?continue=//mal.example")) {
            HttpResponse<String> semSessao = buscar("/oauth2/authorize" + consulta, null);
            assertThat(semSessao.headers().allValues("Set-Cookie")).as("pedido inválido nem é guardado").isEmpty();
            paginaDeErroDoSite(semSessao);
        }
        HttpResponse<String> cabecalho = http.send(HttpRequest.newBuilder(uri(
                enderecoDoPedido(registrar("Claude", VOLTA), Map.of()))).header("X-Forwarded-Host", "mal.example").build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(local(entrarPeloGoogle(cookieDe(cabecalho)))).startsWith(uri("/oauth2/authorize?").toString());
    }

    // ===== REGISTRO =====

    @ParameterizedTest
    @ValueSource(strings = {"http://ia.example/volta", "https://*.example/volta", "https://ia.example/volta#x",
            "claude://volta", "javascript:alert(1)", "https://a.example/x,https://b.example/y",
            "http://localhost.mal.example/x", "http://localhost@mal.example/x", "http://127.0.0.2/x", "https:///x"})
    @DisplayName("Retorno que não é https nem deste computador é recusado")
    void retornosRecusados(String retorno) throws Exception {
        HttpResponse<String> resposta = pedirRegistro("IA", retorno);
        assertThat(resposta.statusCode()).isEqualTo(400);
        assertThat(resposta.body()).contains("invalid_redirect_uri");
        assertThat(contar("oauth2_registered_client")).isZero();
    }

    @Test
    @DisplayName("Vale a nossa regra, não a que o cliente pede: sem segredo, só código e renovação")
    void registroForcado() throws Exception {
        HttpResponse<String> resposta = enviarJson("/oauth2/register", Map.of("client_name", "<b>IA</b>",
                "redirect_uris", List.of(VOLTA), "token_endpoint_auth_method", "client_secret_basic",
                "grant_types", List.of("client_credentials", "authorization_code"), "scope", "jogo:ler admin"), null);
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(201);
        JsonNode cliente = JSON.readTree(resposta.body());
        assertThat(cliente.has("client_secret")).isFalse();
        assertThat(cliente.path("token_endpoint_auth_method").asString()).isEqualTo("none");
        assertThat(cliente.path("client_name").asString()).isEqualTo("<b>IA</b>");
        assertThat(cliente.path("grant_types").toString()).contains("authorization_code", "refresh_token")
                .doesNotContain("client_credentials");
        assertThat(cliente.path("scope").asString()).doesNotContain("admin");

        assertThat(pedirRegistro("n".repeat(81), VOLTA).statusCode()).isEqualTo(400);
        assertThat(pedirRegistro("n".repeat(80), VOLTA).statusCode()).isEqualTo(201);
    }

    @ParameterizedTest
    @ValueSource(ints = {0x200B, 0x200D, 0x202E, 0x2066, 0xFEFF, 0x00AD, 0xE0001, 0x0A, 0x7F})
    @DisplayName("Nome com caractere invisível ou de inversão de texto é recusado")
    void nomeInvisivel(int caractere) throws Exception {
        HttpResponse<String> resposta = pedirRegistro("Clau" + Character.toString(caractere) + "de", VOLTA);
        assertThat(resposta.statusCode()).isEqualTo(400);
        assertThat(resposta.body()).contains("invalid_client_metadata");
        registrar("Cláudio 助手 🤖", VOLTA);
    }

    @Test
    @DisplayName("Registro acima de 64 KB: 413 sem ler o resto, com ou sem o tamanho declarado")
    void registroGrande() throws Exception {
        String registro = JSON.writeValueAsString(Map.of("client_name", "Ação", "redirect_uris", List.of(VOLTA)));
        int teto = 64 * 1024;
        int bytes = registro.getBytes(StandardCharsets.UTF_8).length;
        String noTeto = registro + " ".repeat(teto - bytes);
        for (boolean declarado : new boolean[]{true, false}) {
            HttpResponse<String> aceito = registrarCorpo(noTeto, declarado);
            assertThat(aceito.statusCode()).as(aceito.body()).isEqualTo(201);
            assertThat(JSON.readTree(aceito.body()).path("client_name").asString()).isEqualTo("Ação");
            assertThat(registrarCorpo(noTeto + " ", declarado).statusCode()).isEqualTo(413);
        }
        assertThat(contar("oauth2_registered_client")).isEqualTo(2);

        // A resposta chega com o envio ainda aberto: ninguém esperou o fim do corpo
        try (Socket tomada = new Socket("127.0.0.1", porta)) {
            tomada.setSoTimeout(5000);
            tomada.getOutputStream().write(("POST /oauth2/register HTTP/1.1\r\nHost: 127.0.0.1\r\n"
                    + "Content-Type: application/json\r\nTransfer-Encoding: chunked\r\n\r\n"
                    + Integer.toHexString(teto + 1) + "\r\n" + noTeto + " \r\n").getBytes(StandardCharsets.UTF_8));
            tomada.getOutputStream().flush();
            assertThat(new String(tomada.getInputStream().readNBytes(12), StandardCharsets.UTF_8)).isEqualTo("HTTP/1.1 413");
        }
    }

    private HttpResponse<String> registrarCorpo(String corpo, boolean declarado) throws Exception {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        return http.send(HttpRequest.newBuilder(uri("/oauth2/register")).header("Content-Type", "application/json")
                .header("Accept", "application/json").POST(declarado ? HttpRequest.BodyPublishers.ofByteArray(bytes)
                        : HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(bytes))).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("Dez registros por hora por endereço; o excesso aparece no log. O token tem limite próprio")
    void limiteDeRegistro(CapturedOutput saida) throws Exception {
        for (int i = 0; i < 10; i++) {
            registrar("IA " + i, VOLTA);
        }
        assertThat(pedirRegistro("IA", VOLTA).statusCode()).isEqualTo(429);
        assertThat(saida.getAll()).contains("Limite de pedidos das IAs excedido em /oauth2/register");
        // Mais do que o balde do login (100 nos testes) aceitaria
        for (int i = 0; i < 110; i++) {
            assertThat(renovar("nao-existe", "x", 401).path("error").asString()).isEqualTo("invalid_client");
        }
    }

    // ===== PEDIDO =====

    @Test
    @DisplayName("Retorno diferente do registrado, ou sem PKCE S256: sem tela e sem código")
    void pedidoRecusado() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        for (String outro : List.of("https://ia.example/volta/", "https://ia.example/volta?x=1", "https://mal.example/volta")) {
            paginaDeErroDoSite(buscar(enderecoDoPedido(cliente, Map.of("redirect_uri", outro)), cookie));
        }
        for (Map<String, String> pkce : List.of(Map.of("code_challenge", "", "code_challenge_method", ""),
                Map.of("code_challenge", VERIFICADOR, "code_challenge_method", "plain"))) {
            HttpResponse<String> resposta = buscar(enderecoDoPedido(cliente, pkce), cookie);
            assertThat(local(resposta)).startsWith(VOLTA).contains("error=invalid_request").doesNotContain("code=");
        }
        assertThat(contar("oauth2_authorization")).isZero();
    }

    @Test
    @DisplayName("Neste computador a porta pode mudar, o caminho não")
    void portaLocal() throws Exception {
        for (String maquina : List.of("localhost", "127.0.0.1", "[::1]")) {
            String cliente = registrar("Local", "http://" + maquina + ":3000/volta");
            String retorno = "http://" + maquina + ":51234/volta";
            String state = pedir(cliente, Map.of("redirect_uri", retorno));
            JsonNode tela = consultar(cliente, state, cookie, 200);
            assertThat(tela.path("retorno").asString()).isEqualTo(retorno);
            assertThat(tela.path("local").asBoolean()).isTrue();
            paginaDeErroDoSite(buscar(enderecoDoPedido(cliente,
                    Map.of("redirect_uri", "http://" + maquina + ":51234/outro")), cookie));
        }
    }

    @Test
    @DisplayName("resource alheio é recusado no pedido e na troca; o token sai só para o nosso /mcp")
    void recursoAlheio() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        for (String alheio : List.of("https://outro.example/mcp", RECURSO + "/", SITE)) {
            assertThat(local(buscar(enderecoDoPedido(cliente, Map.of("resource", alheio)), cookie)))
                    .startsWith(VOLTA).contains("error=invalid_target");
        }
        String codigo = autorizar(cliente, Map.of("resource", RECURSO), jogoId, "LEITURA");
        assertThat(trocar(cliente, codigo, Map.of("resource", "https://outro.example/mcp"), 400).path("error").asString())
                .isEqualTo("invalid_target");

        Tokens tokens = conectar(cliente, jogoId, "LEITURA");
        assertThat(mcp(tokens.acesso())).isEqualTo(200);
        jdbc.update("UPDATE oauth2_authorization SET access_token_metadata = REPLACE(access_token_metadata, ?, ?)",
                RECURSO, "https://outro.example/mcp");
        assertThat(mcp(tokens.acesso())).isEqualTo(401);
    }

    // ===== QUEM AUTORIZA =====

    @Test
    @DisplayName("Conta pendente ou banida não recebe tela nem código, mesmo com sessão aberta")
    void pendenteEBanido() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String state = pedir(cliente, Map.of());
        escolher(state, jogoId, "PROPOR", cookie, 204);

        situacao(UsuarioStatus.PENDENTE);
        assertThat(local(buscar(enderecoDoPedido(cliente, Map.of()), cookie))).isEqualTo(SITE);
        assertThat(local(consentir(cliente, state, cookie, "jogo:ler"))).isEqualTo(SITE);
        situacao(UsuarioStatus.BANIDO);
        assertThat(local(consentir(cliente, state, cookie, "jogo:ler"))).isEqualTo(SITE + "/login?error=conta_banida");
        assertThat(contar("conexoes_ia")).isZero();
    }

    @Test
    @DisplayName("Mestre de outro jogo, ou jogador do jogo, não conecta")
    void mestreDeOutroJogo() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        Usuario intruso = usuario("Intruso", "MESTRE");
        participar(intruso, RoleJogo.JOGADOR);
        String dele = sessaoDe(sessoes, intruso);
        String state = estado(buscar(enderecoDoPedido(cliente, Map.of()), dele));

        assertThat(consultar(cliente, state, dele, 200).path("jogos").size()).isZero();
        escolher(state, jogoId, "LEITURA", dele, 403);
        assertThat(local(consentir(cliente, state, dele, "jogo:ler"))).contains("error=access_denied");
        assertThat(contar("conexoes_ia")).isZero();
    }

    @Test
    @DisplayName("Quem deixou de ser Mestre entre a escolha e o aceite não conecta")
    void perdeuOJogoNoMeio() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String state = pedir(cliente, Map.of());
        escolher(state, jogoId, "PROPOR", cookie, 204);
        jdbc.update("UPDATE jogo_participantes SET role = 'JOGADOR' WHERE jogo_id = ?", jogoId);

        assertThat(local(consentir(cliente, state, cookie, "jogo:ler"))).contains("error=access_denied");
        assertThat(contar("conexoes_ia")).isZero();
    }

    @Test
    @DisplayName("Pedido de outra pessoa não existe para mim; a escolha só vale na sessão em que foi feita")
    void estadoDeOutraSessao() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String state = pedir(cliente, Map.of());
        String outraPessoa = sessaoDe(sessoes, usuario("Outra", "MESTRE"));
        consultar(cliente, state, outraPessoa, 404);
        escolher(state, jogoId, "LEITURA", outraPessoa, 404);
        paginaDeErroDoSite(consentir(cliente, state, outraPessoa, "jogo:ler"));
        consultar(registrar("Outro", VOLTA), state, cookie, 404);

        escolher(state, jogoId, "PROPOR", cookie, 204);
        assertThat(local(consentir(cliente, state, sessaoDe(sessoes, mestre), "jogo:ler"))).contains("error=access_denied");

        String primeiro = pedir(cliente, Map.of());
        String segundo = pedir(cliente, Map.of());
        escolher(primeiro, jogoId, "PROPOR", cookie, 204);
        assertThat(local(consentir(cliente, segundo, cookie, "jogo:ler"))).contains("error=access_denied");
        assertThat(contar("conexoes_ia")).isZero();
    }

    @Test
    @DisplayName("A tela mostra para onde volta de verdade, os jogos da pessoa e o que foi pedido; nada é lembrado")
    void telaDeAutorizacao() throws Exception {
        String cliente = registrar("Claude", "https://site-falso.example/volta");
        Map<String, String> pedido = Map.of("redirect_uri", "https://site-falso.example/volta", "scope", "jogo:ler offline_access");
        String state = pedir(cliente, pedido);

        JsonNode tela = consultar(cliente, state, cookie, 200);
        assertThat(tela.path("nome").asString()).isEqualTo("Claude");
        assertThat(tela.path("retorno").asString()).isEqualTo("https://site-falso.example/volta");
        assertThat(tela.path("local").asBoolean()).isFalse();
        assertThat(tela.path("escopos").toString()).isEqualTo("[\"jogo:ler\",\"offline_access\"]");
        assertThat(tela.path("jogos").valueStream().map(j -> j.path("id").asLong())).containsExactly(jogoId);

        escolher(state, jogoId, "PROPOR", cookie, 400);
        escolher(state, jogoId, "LEITURA", cookie, 204);
        assertThat(local(consentir(cliente, state, cookie, "jogo:ler"))).contains("code=");
        assertThat(jdbc.queryForObject("SELECT nivel FROM conexoes_ia", String.class)).isEqualTo("LEITURA");

        assertThat(local(buscar(enderecoDoPedido(cliente, pedido), cookie))).startsWith(SITE + "/ia/autorizar?");
    }

    @Test
    @DisplayName("Aceitar só a leitura rebaixa a escolha; cancelar não conecta")
    void nivelNuncaPassaDoAceito() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String state = pedir(cliente, Map.of());
        escolher(state, jogoId, "PROPOR", cookie, 204);
        consentir(cliente, state, cookie, "jogo:ler");
        assertThat(jdbc.queryForObject("SELECT nivel FROM conexoes_ia", String.class)).isEqualTo("LEITURA");

        String cancelado = pedir(cliente, Map.of());
        escolher(cancelado, jogoId, "PROPOR", cookie, 204);
        assertThat(local(consentir(cliente, cancelado, cookie))).startsWith(VOLTA).contains("error=access_denied", "state=meu");
        assertThat(contar("conexoes_ia")).isEqualTo(1);
    }

    @Test
    @DisplayName("Quem pede JSON recebe o destino em 200, igual ao do redirecionamento; pedido já usado segue como erro")
    void destinoEmJson() throws Exception {
        String retorno = VOLTA + "?de=x%22";
        String cliente = registrar("Claude", retorno);
        Map<String, String> pedido = Map.of("redirect_uri", retorno, "state", "a b&c\"é");

        String state = pedir(cliente, pedido);
        escolher(state, jogoId, "LEITURA", cookie, 204);
        HttpResponse<String> aceite = consentirEmJson(cliente, state, cookie, "jogo:ler");
        String destino = destino(aceite);
        String codigo = parametro(destino, "code");
        String igual = pedir(cliente, pedido);
        escolher(igual, jogoId, "LEITURA", cookie, 204);
        String local = local(consentir(cliente, igual, cookie, "jogo:ler"));
        assertThat(destino).startsWith(retorno).isEqualTo(local.replace(parametro(local, "code"), codigo));
        assertThat(parametro(destino, "state")).isEqualTo("a b&c\"é");
        Tokens tokens = Tokens.de(trocar(cliente, codigo, Map.of("redirect_uri", retorno), 200));
        assertThat(mcp(tokens.acesso())).isEqualTo(200);

        HttpResponse<String> usado = consentirEmJson(cliente, state, cookie, "jogo:ler");
        assertThat(usado.statusCode()).isEqualTo(400);
        assertThat(usado.body()).doesNotContain("destino", "code=");
        paginaDeErroDoSite(consentir(cliente, state, cookie, "jogo:ler"));

        String recusado = pedir(cliente, pedido);
        String recusadoLocal = pedir(cliente, pedido);
        assertThat(destino(consentirEmJson(cliente, recusado, cookie))).contains("error=access_denied")
                .isEqualTo(local(consentir(cliente, recusadoLocal, cookie)));
        assertThat(ativas()).isEqualTo(2);
    }

    @Test
    @DisplayName("Em JSON a sessão continua exigida, e um pedido novo não vira destino")
    void destinoEmJsonExigeSessao() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String state = pedir(cliente, Map.of());
        escolher(state, jogoId, "LEITURA", cookie, 204);
        String outraPessoa = sessaoDe(sessoes, usuario("Outra", "MESTRE"));

        assertThat(consentirEmJson(cliente, state, "SESSIONID=nada", "jogo:ler").statusCode()).isEqualTo(401);
        assertThat(consentirEmJson(cliente, state, outraPessoa, "jogo:ler").statusCode()).isEqualTo(400);
        assertThat(contar("conexoes_ia")).isZero();

        HttpResponse<String> novo = http.send(HttpRequest.newBuilder(uri(enderecoDoPedido(cliente, Map.of())))
                .header("Cookie", cookie).header("Accept", "application/json").build(), HttpResponse.BodyHandlers.ofString());
        assertThat(local(novo)).startsWith(SITE + "/ia/autorizar?");
    }

    private static String destino(HttpResponse<String> resposta) throws Exception {
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(200);
        assertThat(resposta.headers().allValues("Cache-Control")).containsExactly("no-store");
        assertThat(resposta.headers().firstValue("Location")).isEmpty();
        JsonNode corpo = JSON.readTree(resposta.body());
        assertThat(corpo.propertyNames()).containsExactly("destino");
        return corpo.path("destino").asString();
    }

    @Test
    @DisplayName("Dois cliques em Autorizar: uma conexão só, e um único código vale, mesmo na última vaga")
    void doisCliques() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        for (int i = 0; i < 9; i++) {
            conexoes.criarChave(jogoId, "Chave " + i, NivelConexaoIa.LEITURA, 30);
        }
        for (int rodada = 0; rodada < 10; rodada++) {
            String state = pedir(cliente, Map.of());
            escolher(state, jogoId, "PROPOR", cookie, 204);
            HttpRequest aceite = formulario("/oauth2/authorize", cookie, Map.of("client_id", cliente, "state", state,
                    "scope", "jogo:ler"));
            var juntos = List.of(http.sendAsync(aceite, HttpResponse.BodyHandlers.ofString()),
                    http.sendAsync(aceite, HttpResponse.BodyHandlers.ofString()));
            List<Tokens> vivos = new ArrayList<>();
            for (var resposta : juntos) {
                if (local(resposta.get()).contains("code=")) {
                    HttpResponse<String> troca = http.send(formulario("/oauth2/token", null, Map.of(
                            "grant_type", "authorization_code", "client_id", cliente, "redirect_uri", VOLTA,
                            "code", parametro(local(resposta.get()), "code"), "code_verifier", VERIFICADOR)),
                            HttpResponse.BodyHandlers.ofString());
                    assertThat(troca.statusCode()).as(troca.body()).isIn(200, 400);
                    if (troca.statusCode() == 200) {
                        vivos.add(Tokens.de(JSON.readTree(troca.body())));
                    }
                }
            }
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM conexoes_ia WHERE tipo = 'OAUTH'", Long.class)).isEqualTo(1);
            assertThat(vivos).hasSize(1);
            assertThat(mcp(vivos.getFirst().acesso())).isEqualTo(200);
            jdbc.update("DELETE FROM oauth2_authorization");
            jdbc.update("DELETE FROM conexoes_ia WHERE tipo = 'OAUTH'");
        }
    }

    @Test
    @DisplayName("Desligado pelo administrador: 503 no fluxo inteiro, sem perder a conexão")
    void desligado() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        Tokens tokens = conectar(cliente, jogoId, "LEITURA");
        conexoes.definirLigada(false);
        assertThat(pedirRegistro("IA", VOLTA).statusCode()).isEqualTo(503);
        assertThat(buscar(enderecoDoPedido(cliente, Map.of()), cookie).statusCode()).isEqualTo(503);
        renovar(cliente, tokens.renovacao(), 503);
        conexoes.definirLigada(true);
        renovar(cliente, tokens.renovacao(), 200);
    }

    // ===== TOKENS =====

    @Test
    @DisplayName("Código usado duas vezes encerra a conexão; PKCE errado não troca")
    void codigoRepetido() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String codigo = autorizar(cliente, Map.of(), jogoId, "LEITURA");
        trocar(cliente, codigo, Map.of("code_verifier", "x".repeat(64)), 400);
        Tokens tokens = Tokens.de(trocar(cliente, codigo, Map.of(), 200));
        assertThat(mcp(tokens.acesso())).isEqualTo(200);

        assertThat(trocar(cliente, codigo, Map.of(), 400).path("error").asString()).isEqualTo("invalid_grant");
        assertThat(mcp(tokens.acesso())).isEqualTo(401);
        assertThat(ativas()).isZero();
    }

    @Test
    @DisplayName("Código 5 minutos, acesso 15 minutos, renovação 30 dias; vencidos não valem")
    void validades() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        autorizar(cliente, Map.of(), jogoId, "LEITURA");
        assertThat(segundos("authorization_code")).isEqualTo(300);
        String codigo = autorizar(cliente, Map.of(), jogoId, "LEITURA");
        jdbc.update("UPDATE oauth2_authorization SET authorization_code_issued_at = ?, "
                + "authorization_code_expires_at = ?", haUmaHora(0), haUmaHora(1));
        trocar(cliente, codigo, Map.of(), 400);
        jdbc.update("DELETE FROM oauth2_authorization");

        Tokens tokens = conectar(cliente, jogoId, "LEITURA");
        assertThat(segundos("access_token")).isEqualTo(900);
        assertThat(segundos("refresh_token")).isEqualTo(30L * 24 * 3600);
        jdbc.update("UPDATE oauth2_authorization SET access_token_issued_at = ?, access_token_expires_at = ?", haUmaHora(0), haUmaHora(1));
        assertThat(mcp(tokens.acesso())).isEqualTo(401);
        jdbc.update("UPDATE oauth2_authorization SET refresh_token_issued_at = ?, refresh_token_expires_at = ?", haUmaHora(0), haUmaHora(1));
        assertThat(renovar(cliente, tokens.renovacao(), 400).path("error").asString()).isEqualTo("invalid_grant");
    }

    @Test
    @DisplayName("Nenhum valor emitido fica legível no banco, em etapa nenhuma")
    void nadaLegivelNoBanco() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        List<String> emitidos = new ArrayList<>();

        String state = pedir(cliente, Map.of());
        emitidos.add(state);
        assertSoResumos(emitidos, "state", state);

        escolher(state, jogoId, "PROPOR", cookie, 204);
        String codigo = parametro(local(consentir(cliente, state, cookie, "jogo:ler", "jogo:propor")), "code");
        emitidos.add(codigo);
        assertSoResumos(emitidos, "authorization_code_value", codigo);

        Tokens primeiros = Tokens.de(trocar(cliente, codigo, Map.of(), 200));
        emitidos.addAll(List.of(primeiros.acesso(), primeiros.renovacao()));
        assertSoResumos(emitidos, "access_token_value", primeiros.acesso());
        assertSoResumos(emitidos, "refresh_token_value", primeiros.renovacao());

        Tokens segundos = Tokens.de(renovar(cliente, primeiros.renovacao(), 200));
        emitidos.addAll(List.of(segundos.acesso(), segundos.renovacao()));
        assertSoResumos(emitidos, "access_token_value", segundos.acesso());
        assertSoResumos(emitidos, "refresh_token_value", segundos.renovacao());

        // Só o acesso: a linha continua, invalidada, e a renovação segue valendo
        assertThat(desligar(cliente, segundos.acesso())).isEqualTo(200);
        assertThat(mcp(segundos.acesso())).isEqualTo(401);
        assertSoResumos(emitidos, "access_token_value", segundos.acesso());
        Tokens terceiros = Tokens.de(renovar(cliente, segundos.renovacao(), 200));
        emitidos.addAll(List.of(terceiros.acesso(), terceiros.renovacao()));
        assertThat(mcp(terceiros.acesso())).isEqualTo(200);

        assertThat(desligar(cliente, terceiros.renovacao())).isEqualTo(200);
        assertThat(contar("oauth2_authorization")).isZero();
        assertThat(bancoInteiro()).doesNotContain(emitidos);
    }

    @Test
    @DisplayName("O resumo copiado do banco não serve de credencial")
    void resumoNaoEntra() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String codigo = autorizar(cliente, Map.of(), jogoId, "LEITURA");
        String doCodigo = jdbc.queryForObject("SELECT authorization_code_value FROM oauth2_authorization", String.class);
        for (String copia : List.of(doCodigo, doCodigo.substring("sha256:".length()))) {
            trocar(cliente, copia, Map.of(), 400);
        }
        Tokens tokens = Tokens.de(trocar(cliente, codigo, Map.of(), 200));
        Map<String, Object> linha = jdbc.queryForMap("SELECT access_token_value, refresh_token_value FROM oauth2_authorization");
        for (int corte : new int[]{0, "sha256:".length()}) {
            assertThat(mcp(linha.get("access_token_value").toString().substring(corte))).isEqualTo(401);
            renovar(cliente, linha.get("refresh_token_value").toString().substring(corte), 400);
        }
        assertThat(mcp(tokens.acesso())).isEqualTo(200);
    }

    @Test
    @DisplayName("Renovação antiga reapresentada depois do prazo derruba a conexão; só o resumo dela é guardado")
    void reusoTardio(CapturedOutput saida) throws Exception {
        String cliente = registrar("Claude", VOLTA);
        Tokens primeiros = conectar(cliente, jogoId, "LEITURA");
        Tokens segundos = Tokens.de(renovar(cliente, primeiros.renovacao(), 200));
        assertThat(jdbc.queryForObject("SELECT resumo FROM oauth2_renovacao_trocada", String.class))
                .isEqualTo("sha256:" + sha256(primeiros.renovacao()));
        envelhecerTrocas(31);

        assertThat(renovar(cliente, primeiros.renovacao(), 400).path("error").asString()).isEqualTo("invalid_grant");

        assertThat(mcp(segundos.acesso())).isEqualTo(401);
        renovar(cliente, segundos.renovacao(), 400);
        assertThat(ativas()).isZero();
        assertThat(saida.getAll()).contains("encerrada: renovação antiga reapresentada")
                .doesNotContain(primeiros.renovacao(), segundos.renovacao(), segundos.acesso());
    }

    @Test
    @DisplayName("A última trocada, repetida em até 30 segundos, é só recusada; a penúltima derruba mesmo assim")
    void reusoImediato() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        Tokens primeiros = conectar(cliente, jogoId, "LEITURA");
        Tokens segundos = Tokens.de(renovar(cliente, primeiros.renovacao(), 200));

        assertThat(renovar(cliente, primeiros.renovacao(), 400).path("error").asString()).isEqualTo("invalid_grant");
        assertThat(mcp(segundos.acesso())).isEqualTo(200);
        Tokens terceiros = Tokens.de(renovar(cliente, segundos.renovacao(), 200));
        assertThat(mcp(terceiros.acesso())).isEqualTo(200);

        renovar(cliente, primeiros.renovacao(), 400);
        assertThat(mcp(terceiros.acesso())).isEqualTo(401);
        assertThat(ativas()).isZero();
    }

    @Test
    @DisplayName("Pedidos simultâneos nunca deixam duas renovações válidas")
    void renovacoesSimultaneas() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        for (int rodada = 0; rodada < 5; rodada++) {
            Tokens tokens = conectar(cliente, jogoId, "LEITURA");
            HttpRequest pedido = formulario("/oauth2/token", null, Map.of("grant_type", "refresh_token",
                    "client_id", cliente, "refresh_token", tokens.renovacao()));
            List<CompletableFuture<HttpResponse<String>>> juntos = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                juntos.add(http.sendAsync(pedido, HttpResponse.BodyHandlers.ofString()));
            }
            List<String> emitidas = new ArrayList<>();
            for (var resposta : juntos) {
                assertThat(resposta.get().statusCode()).as(resposta.get().body()).isIn(200, 400);
                if (resposta.get().statusCode() == 200) {
                    emitidas.add(Tokens.de(JSON.readTree(resposta.get().body())).renovacao());
                }
            }
            assertThat(emitidas).hasSizeLessThanOrEqualTo(1);
            assertThat(jdbc.queryForList("SELECT refresh_token_value FROM oauth2_authorization a JOIN conexoes_ia c "
                    + "ON c.autorizacao_id = a.id WHERE c.revogada_em IS NULL AND a.refresh_token_value IS NOT NULL", String.class))
                    .hasSizeLessThanOrEqualTo(1);
            jdbc.update("DELETE FROM oauth2_authorization");
            jdbc.update("DELETE FROM conexoes_ia");
        }
    }

    @Test
    @DisplayName("Renovação de outro cliente, atual ou antiga, é recusada sem derrubar a conexão alheia")
    void renovacaoDeOutroCliente() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        String outro = registrar("Outro", VOLTA);
        Tokens primeiros = conectar(cliente, jogoId, "LEITURA");
        Tokens segundos = Tokens.de(renovar(cliente, primeiros.renovacao(), 200));
        envelhecerTrocas(3600);

        renovar(outro, primeiros.renovacao(), 400);
        renovar(outro, segundos.renovacao(), 400);
        assertThat(desligar(outro, segundos.renovacao())).isNotEqualTo(200);

        assertThat(mcp(segundos.acesso())).isEqualTo(200);
        renovar(cliente, segundos.renovacao(), 200);
    }

    @Test
    @DisplayName("A IA que se desconecta encerra a conexão; token desconhecido responde 200, como manda a norma")
    void desligarPelaIa() throws Exception {
        String cliente = registrar("Claude", VOLTA);
        Tokens tokens = conectar(cliente, jogoId, "LEITURA");
        assertThat(desligar(cliente, "desconhecido")).isEqualTo(200);
        assertThat(mcp(tokens.acesso())).isEqualTo(200);

        assertThat(desligar(cliente, tokens.renovacao())).isEqualTo(200);
        assertThat(mcp(tokens.acesso())).isEqualTo(401);
        assertThat(ativas()).isZero();
    }

    @Test
    @DisplayName("Token de acesso não vale em /api, nem a renovação no /mcp")
    void portasSeparadas() throws Exception {
        Tokens tokens = conectar(registrar("Claude", VOLTA), jogoId, "PROPOR");
        assertThat(mcp(tokens.renovacao())).isEqualTo(401);
        HttpResponse<String> api = http.send(HttpRequest.newBuilder(uri("/api/v1/jogos"))
                .header("Authorization", "Bearer " + tokens.acesso()).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(api.statusCode()).isEqualTo(401);
    }

    // ===== METADADOS E LIMPEZA =====

    @Test
    @DisplayName("O 401 leva aos metadados, e eles só anunciam o que existe aqui")
    void descoberta() throws Exception {
        HttpResponse<String> semToken = enviarJson("/mcp", Map.of(), null);
        assertThat(semToken.statusCode()).isEqualTo(401);
        assertThat(semToken.headers().firstValue("WWW-Authenticate")).contains("Bearer resource_metadata=\"" + SITE
                + "/.well-known/oauth-protected-resource/mcp\", scope=\"jogo:ler jogo:propor\"");

        for (String caminho : List.of("", "/mcp")) {
            JsonNode recurso = JSON.readTree(buscar("/.well-known/oauth-protected-resource" + caminho, null).body());
            assertThat(recurso.path("resource").asString()).isEqualTo(RECURSO);
            assertThat(recurso.path("authorization_servers").toString()).isEqualTo("[\"" + SITE + "\"]");
            assertThat(recurso.path("scopes_supported").toString()).isEqualTo("[\"jogo:ler\",\"jogo:propor\"]");
        }

        JsonNode servidor = JSON.readTree(buscar("/.well-known/oauth-authorization-server", null).body());
        assertThat(servidor.path("issuer").asString()).isEqualTo(SITE);
        assertThat(servidor.path("authorization_endpoint").asString()).isEqualTo(SITE + "/oauth2/authorize");
        assertThat(servidor.path("token_endpoint").asString()).isEqualTo(SITE + "/oauth2/token");
        assertThat(servidor.path("registration_endpoint").asString()).isEqualTo(SITE + "/oauth2/register");
        assertThat(servidor.path("revocation_endpoint").asString()).isEqualTo(SITE + "/oauth2/revoke");
        assertThat(servidor.path("code_challenge_methods_supported").toString()).isEqualTo("[\"S256\"]");
        assertThat(servidor.path("token_endpoint_auth_methods_supported").toString()).isEqualTo("[\"none\"]");
        assertThat(servidor.path("grant_types_supported").toString()).isEqualTo("[\"authorization_code\",\"refresh_token\"]");
        assertThat(servidor.path("scopes_supported").toString()).contains("jogo:ler", "jogo:propor", "offline_access");
        assertThat(servidor.propertyNames()).doesNotContain("jwks_uri", "introspection_endpoint",
                "authorization_response_iss_parameter_supported", "dpop_signing_alg_values_supported");
    }

    @Test
    @DisplayName("Limpeza diária: sai o registro sem conexão há 7 dias e o pedido abandonado; quem está em uso fica")
    void limpezaDiaria() throws Exception {
        String emUso = registrar("Em uso", VOLTA);
        Tokens tokens = conectar(emUso, jogoId, "LEITURA");
        String abandonado = registrar("Abandonado", VOLTA);
        pedir(abandonado, Map.of());
        String semToken = registrar("Sem token", VOLTA);
        autorizar(semToken, Map.of(), jogoId, "LEITURA");
        envelhecer("oauth2_registered_client", "client_id_issued_at", 8);
        envelhecer("oauth2_authorization", "criada_em", 8);
        String recente = registrar("Recente", VOLTA);

        limpeza.limpar();

        assertThat(jdbc.queryForList("SELECT client_id FROM oauth2_registered_client", String.class))
                .containsExactlyInAnyOrder(emUso, recente, semToken);
        assertThat(contar("oauth2_authorization")).isEqualTo(1);
        assertThat(ativas()).isEqualTo(1);
        assertThat(mcp(tokens.acesso())).isEqualTo(200);
    }

    // ===== PASSOS =====

    private record Tokens(String acesso, String renovacao) {
        static Tokens de(JsonNode resposta) {
            return new Tokens(resposta.path("access_token").asString(), resposta.path("refresh_token").asString());
        }
    }

    private HttpResponse<String> pedirRegistro(String nome, String retorno) throws Exception {
        return enviarJson("/oauth2/register", Map.of("client_name", nome, "redirect_uris", List.of(retorno),
                "token_endpoint_auth_method", "none", "grant_types", List.of("authorization_code", "refresh_token"),
                "response_types", List.of("code"), "scope", "jogo:ler jogo:propor"), null);
    }

    private String registrar(String nome, String retorno) throws Exception {
        HttpResponse<String> resposta = pedirRegistro(nome, retorno);
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(201);
        return JSON.readTree(resposta.body()).path("client_id").asString();
    }

    private static String enderecoDoPedido(String cliente, Map<String, String> trocas) throws Exception {
        Map<String, String> campos = new LinkedHashMap<>(Map.of("response_type", "code", "client_id", cliente,
                "redirect_uri", VOLTA, "state", "meu", "code_challenge_method", "S256", "code_challenge",
                Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256")
                        .digest(VERIFICADOR.getBytes(StandardCharsets.UTF_8)))));
        campos.putAll(trocas);
        campos.values().removeIf(String::isEmpty);
        return "/oauth2/authorize?" + codificar(campos);
    }

    /** Até a tela de autorização; devolve o state que o servidor deu a ela. */
    private String pedir(String cliente, Map<String, String> trocas) throws Exception {
        return estado(buscar(enderecoDoPedido(cliente, trocas), cookie));
    }

    /** Quem erra o endereço fica no site: o Spring dá 400 e o ErroController leva à página de erro. */
    private static void paginaDeErroDoSite(HttpResponse<String> resposta) {
        assertThat(local(resposta)).startsWith(SITE).doesNotContain("example", "/ia/autorizar", "code=");
    }

    private static String estado(HttpResponse<String> resposta) {
        assertThat(local(resposta)).as(resposta.body()).startsWith(SITE + "/ia/autorizar?");
        return parametro(local(resposta), "state");
    }

    private JsonNode consultar(String cliente, String state, String quem, int esperado) throws Exception {
        HttpResponse<String> resposta = buscar("/api/v1/ia/autorizacoes?"
                + codificar(Map.of("client_id", cliente, "state", state)), quem);
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(esperado);
        return JSON.readTree(resposta.body());
    }

    private void escolher(String state, Long jogo, String nivel, String quem, int esperado) throws Exception {
        HttpResponse<String> resposta = enviarJson("/api/v1/ia/autorizacoes",
                Map.of("state", state, "jogoId", jogo, "nivel", nivel), quem);
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(esperado);
    }

    private HttpResponse<String> consentir(String cliente, String state, String quem, String... escopos) throws Exception {
        return responderPedido("text/html,application/xhtml+xml,*/*;q=0.8", cliente, state, quem, escopos);
    }

    private HttpResponse<String> consentirEmJson(String cliente, String state, String quem, String... escopos) throws Exception {
        return responderPedido("application/json", cliente, state, quem, escopos);
    }

    private HttpResponse<String> responderPedido(String aceita, String cliente, String state, String quem, String... escopos)
            throws Exception {
        String corpo = codificar(Map.of("client_id", cliente, "state", state))
                + Arrays.stream(escopos).map(e -> "&scope=" + codificar(e)).collect(Collectors.joining());
        return http.send(HttpRequest.newBuilder(uri("/oauth2/authorize")).header("Cookie", quem).header("Accept", aceita)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private String autorizar(String cliente, Map<String, String> trocas, Long jogo, String nivel) throws Exception {
        String state = pedir(cliente, trocas);
        escolher(state, jogo, nivel, cookie, 204);
        HttpResponse<String> resposta = consentir(cliente, state, cookie, "jogo:ler", "jogo:propor");
        assertThat(local(resposta)).as(resposta.body()).startsWith(VOLTA).contains("state=meu", "code=");
        return parametro(local(resposta), "code");
    }

    private Tokens conectar(String cliente, Long jogo, String nivel) throws Exception {
        return Tokens.de(trocar(cliente, autorizar(cliente, Map.of(), jogo, nivel), Map.of(), 200));
    }

    private JsonNode trocar(String cliente, String codigo, Map<String, String> trocas, int esperado) throws Exception {
        Map<String, String> campos = new LinkedHashMap<>(Map.of("grant_type", "authorization_code", "client_id", cliente,
                "code", codigo, "redirect_uri", VOLTA, "code_verifier", VERIFICADOR));
        campos.putAll(trocas);
        return json(formulario("/oauth2/token", null, campos), esperado);
    }

    private JsonNode renovar(String cliente, String renovacao, int esperado) throws Exception {
        return json(formulario("/oauth2/token", null, Map.of("grant_type", "refresh_token", "client_id", cliente,
                "refresh_token", renovacao)), esperado);
    }

    private int desligar(String cliente, String token) throws Exception {
        return http.send(formulario("/oauth2/revoke", null, Map.of("client_id", cliente, "token", token)),
                HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private int mcp(String token) throws Exception {
        return pedirAoMcp(token, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}").statusCode();
    }

    private String chamar(String token, String ferramenta) throws Exception {
        HttpResponse<String> resposta = pedirAoMcp(token, JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", 1,
                "method", "tools/call", "params", Map.of("name", ferramenta, "arguments", Map.of()))));
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(200);
        return resposta.body();
    }

    private HttpResponse<String> pedirAoMcp(String token, String corpo) throws Exception {
        return http.send(HttpRequest.newBuilder(uri("/mcp")).header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
    }

    /** O login do site inteiro, só com o Google imitado. */
    private HttpResponse<String> entrarPeloGoogle(String sessao) throws Exception {
        when(tokenDoGoogle.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("token")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(google.loadUser(any())).thenReturn(new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_MESTRE")), Map.of("email", mestre.getEmail()), "email"));
        HttpResponse<String> inicio = buscar("/oauth2/authorization/google", sessao);
        String daSessao = sessao != null ? sessao : cookieDe(inicio);
        return buscar("/login/oauth2/code/google?" + codificar(Map.of("code", "x",
                "state", parametro(local(inicio), "state"))), daSessao);
    }

    // ===== APOIO =====

    private void situacao(UsuarioStatus status) {
        jdbc.update("UPDATE usuarios SET status = ? WHERE id = ?", status.name(), mestre.getId());
    }

    private long contar(String tabela) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela, Long.class);
    }

    private long ativas() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM conexoes_ia WHERE revogada_em IS NULL", Long.class);
    }

    private long segundos(String token) {
        return jdbc.queryForObject("SELECT " + token + "_issued_at, " + token + "_expires_at FROM oauth2_authorization",
                (linha, n) -> {
                    Timestamp de = linha.getTimestamp(1);
                    Timestamp ate = linha.getTimestamp(2);
                    return Math.round((ate.getTime() - de.getTime()) / 1000.0);
                });
    }

    private void assertSoResumos(List<String> emitidos, String coluna, String valor) throws Exception {
        assertThat(jdbc.queryForObject("SELECT " + coluna + " FROM oauth2_authorization", String.class))
                .isEqualTo("sha256:" + sha256(valor));
        assertThat(bancoInteiro()).contains(mestre.getEmail()).doesNotContain(emitidos);
    }

    /** Todas as tabelas, cruas, com as colunas binárias (a sessão) lidas como texto. */
    private String bancoInteiro() {
        StringBuilder tudo = new StringBuilder();
        for (String tabela : jdbc.queryForList("SELECT table_name FROM information_schema.tables "
                + "WHERE LOWER(table_schema) = 'public' AND table_type = 'BASE TABLE'", String.class)) {
            jdbc.query("SELECT * FROM \"" + tabela + "\"", linha -> {
                for (int i = 1; i <= linha.getMetaData().getColumnCount(); i++) {
                    Object valor = linha.getObject(i);
                    tudo.append(valor instanceof byte[] || valor instanceof Blob
                            ? new String(linha.getBytes(i), StandardCharsets.ISO_8859_1)
                            : linha.getString(i)).append('\n');
                }
            });
        }
        return tudo.toString();
    }

    private static OffsetDateTime haUmaHora(int minutosDepois) {
        return OffsetDateTime.now().minusHours(1).plusMinutes(minutosDepois);
    }

    private void envelhecerTrocas(int segundos) {
        jdbc.update("UPDATE oauth2_renovacao_trocada SET trocada_em = ?", OffsetDateTime.now().minusSeconds(segundos));
    }

    private void envelhecer(String tabela, String coluna, int dias) {
        jdbc.update("UPDATE " + tabela + " SET " + coluna + " = ?", OffsetDateTime.now().minusDays(dias));
    }

    private static String sha256(String texto) throws Exception {
        return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8)));
    }

    private URI uri(String caminho) {
        return URI.create("http://127.0.0.1:" + porta + caminho);
    }

    private HttpResponse<String> buscar(String caminho, String quem) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(caminho.startsWith("http") ? URI.create(caminho) : uri(caminho));
        if (quem != null) {
            pedido.header("Cookie", quem);
        }
        return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> enviarJson(String caminho, Object corpo, String quem) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(uri(caminho)).header("Content-Type", "application/json")
                .header("Accept", "application/json").POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(corpo)));
        if (quem != null) {
            pedido.header("Cookie", quem);
        }
        return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest formulario(String caminho, String quem, Map<String, String> campos) {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(uri(caminho))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(codificar(campos)));
        if (quem != null) {
            pedido.header("Cookie", quem);
        }
        return pedido.build();
    }

    private JsonNode json(HttpRequest pedido, int esperado) throws Exception {
        HttpResponse<String> resposta = http.send(pedido, HttpResponse.BodyHandlers.ofString());
        assertThat(resposta.statusCode()).as(resposta.body()).isEqualTo(esperado);
        return JSON.readTree(resposta.body());
    }

    private static String codificar(Map<String, String> campos) {
        return campos.entrySet().stream().map(c -> c.getKey() + "=" + codificar(c.getValue())).collect(Collectors.joining("&"));
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private static String local(HttpResponse<String> resposta) {
        return resposta.headers().firstValue("Location").orElse("sem Location: " + resposta.statusCode());
    }

    private static String parametro(String endereco, String nome) {
        return URLDecoder.decode(UriComponentsBuilder.fromUriString(endereco).build().getQueryParams().getFirst(nome),
                StandardCharsets.UTF_8);
    }

    private static String cookieDe(HttpResponse<String> resposta) {
        return resposta.headers().allValues("Set-Cookie").stream().filter(c -> c.startsWith("SESSIONID="))
                .findFirst().orElseThrow().split(";")[0];
    }

    /** Uma sessão como a que o login grava. */
    private static <S extends Session> String sessaoDe(SessionRepository<S> repositorio, Usuario usuario) {
        var papeis = List.of(new SimpleGrantedAuthority("ROLE_MESTRE"));
        var pessoa = new DefaultOAuth2User(papeis, Map.of("email", usuario.getEmail(), "name", usuario.getNome()), "email");
        S sessao = repositorio.createSession();
        sessao.setAttribute("SPRING_SECURITY_CONTEXT",
                new SecurityContextImpl(new OAuth2AuthenticationToken(pessoa, papeis, "google")));
        repositorio.save(sessao);
        return "SESSIONID=" + Base64.getEncoder().encodeToString(sessao.getId().getBytes(StandardCharsets.UTF_8));
    }
}
