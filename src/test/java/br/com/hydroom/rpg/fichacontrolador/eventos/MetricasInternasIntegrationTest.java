package br.com.hydroom.rpg.fichacontrolador.eventos;

import br.com.hydroom.rpg.fichacontrolador.config.PortaDeMetricas;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.service.FichaCalculationService;
import br.com.hydroom.rpg.fichacontrolador.service.metricas.MedidasDaFicha;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Métricas só na porta interna")
class MetricasInternasIntegrationTest extends EventosHttpTestBase {

    private static final String METRICAS = "/actuator/prometheus";

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", () -> "jdbc:h2:mem:metricas;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE");
        // Porta 0: uma livre, escolhida pelo servidor
        registro.add("app.metricas.porta", () -> "0");
        registro.add("management.endpoints.web.exposure.include", () -> "health,prometheus");
    }

    @Autowired private PortaDeMetricas portaDeMetricas;
    @Autowired private MedidasDaFicha medidas;
    @Autowired private FichaCalculationService calculo;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping rotas;
    @Autowired private Environment ambiente;

    private HttpResponse<String> naInterna(String metodo, String caminho) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + portaDeMetricas.porta() + caminho))
                        .method(metodo, HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String ler() throws Exception {
        HttpResponse<String> resposta = naInterna("GET", METRICAS);
        assertThat(resposta.statusCode()).isEqualTo(200);
        return resposta.body();
    }

    /** Socket cru: o HttpClient não deixa forjar o Host. */
    private String statusNaPublica(String caminho, String... cabecalhos) throws IOException {
        try (Socket socket = new Socket("localhost", porta)) {
            StringBuilder pedido = new StringBuilder("GET " + caminho + " HTTP/1.1\r\nConnection: close\r\n");
            boolean temHost = false;
            for (String cabecalho : cabecalhos) {
                pedido.append(cabecalho).append("\r\n");
                temHost |= cabecalho.startsWith("Host:");
            }
            if (!temHost) {
                pedido.append("Host: localhost\r\n");
            }
            socket.getOutputStream().write(pedido.append("\r\n").toString().getBytes(StandardCharsets.US_ASCII));
            String resposta = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(resposta).doesNotContain("jvm_memory");
            return resposta.split(" ")[1];
        }
    }

    @Test
    @DisplayName("Na porta interna só o endereço das métricas existe")
    void portaInterna() throws Exception {
        assertThat(portaDeMetricas.porta()).isPositive().isNotEqualTo(porta);
        assertThat(ler()).contains("jvm_memory_used_bytes");

        for (String caminho : new String[] {"/", "/actuator", "/actuator/health", "/actuator/health/liveness",
                "/actuator/metrics", "/actuator/env", "/api/public/health", "/api/v1/jogos",
                "/oauth2/authorization/google", METRICAS + "/x", METRICAS + "/", "/error"}) {
            assertThat(naInterna("GET", caminho).statusCode()).as(caminho).isEqualTo(404);
        }
        assertThat(naInterna("POST", METRICAS).statusCode()).isEqualTo(404);
    }

    @Test
    @DisplayName("Na porta pública não há métricas, com qualquer cabeçalho, caminho disfarçado ou conta")
    void portaPublica() throws Exception {
        int interna = portaDeMetricas.porta();
        String[][] disfarces = {
                {},
                {"Host: localhost:" + interna},
                {"X-Forwarded-Port: " + interna},
                {"X-Forwarded-Host: localhost:" + interna, "X-Forwarded-Proto: http"},
                {"Forwarded: for=127.0.0.1;by=127.0.0.1:" + interna + ";host=localhost:" + interna},
        };
        for (String[] cabecalhos : disfarces) {
            for (String caminho : new String[] {METRICAS, "/actuator/%70rometheus", METRICAS + ";a=b", "//actuator/prometheus"}) {
                assertThat(statusNaPublica(caminho, cabecalhos)).as(caminho + " " + String.join(",", cabecalhos))
                        .isIn("401", "404", "400");
            }
        }
        String cookie = entrar(usuario("Admin"));
        assertThat(chamar(METRICAS, cookie).statusCode()).isEqualTo(404);
        assertThat(chamar("/actuator/health", null).statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Ler as métricas não consulta o banco: elas saem do que foi guardado")
    void leituraSemConsulta() throws Exception {
        medidas.atualizar();
        double antes = valor(ler(), "ficha_contas_pendentes", "");
        Usuario pendente = usuario("Mais um pendente");
        pendente.setStatus(UsuarioStatus.PENDENTE);
        usuarioRepository.save(pendente);

        assertThat(valor(ler(), "ficha_contas_pendentes", "")).isEqualTo(antes);
        medidas.atualizar();
        assertThat(valor(ler(), "ficha_contas_pendentes", "")).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("As medidas da ficha aparecem e nada identifica pessoa, jogo ou ficha")
    void medidasSemIdentificacao() throws Exception {
        Usuario pessoa = usuarioRepository.save(Usuario.builder().nome("Zebulon Plantado")
                .email("zebulon@plantado.test").provider("google").providerId("plantado-1").role("JOGADOR").build());
        Usuario pendente = usuario("Pendente Plantado");
        pendente.setStatus(UsuarioStatus.PENDENTE);
        usuarioRepository.save(pendente);
        Jogo jogo = jogoRepository.save(Jogo.builder().nome("Reino Plantado").build());
        participa(jogo, pessoa, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Ficha ficha = fichaRepository.save(Ficha.builder().jogo(jogo).nome("Herói Plantado")
                .jogadorId(pessoa.getId()).isNpc(false).build());

        String cookie = entrar(pessoa);
        chamar("/api/v1/fichas/987654321", cookie);
        chamar("/api/v1/fichas/" + ficha.getId(), cookie);
        chamar("/caminho/zebulon@plantado.test", cookie);
        enviarImagem(ficha.getId(), cookie, new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n', 0, 0, 0, 0});
        enviarImagem(987654321L, cookie, new byte[] {1});
        calculo.calcularImpeto(FichaAtributo.builder().build(),
                AtributoConfig.builder().nome("Força Plantada").formulaImpeto("(").build());

        try (Canal um = abrirCanal(cookie); Canal outro = abrirCanal(pessoa)) {
            medidas.atualizar();
            String saida = ler();

            assertThat(valor(saida, "ficha_sse_conexoes", "")).isEqualTo(2);
            assertThat(valor(saida, "ficha_jogos_conectados", "")).isEqualTo(1);
            assertThat(valor(saida, "ficha_contas_pendentes", "")).isGreaterThanOrEqualTo(1);
            assertThat(valor(saida, "ficha_calculo_falhas_total", "tipo=\"impeto\"")).isGreaterThanOrEqualTo(1);
            assertThat(valor(saida, "ficha_imagem_envios_total", "resultado=\"sucesso\"")).isGreaterThanOrEqualTo(1);
            assertThat(valor(saida, "ficha_imagem_envios_total", "resultado=\"recusado\"")).isGreaterThanOrEqualTo(1);
            assertThat(valor(saida, "ficha_imagem_envios_total", "resultado=\"falha\"")).isZero();
            assertThat(saida).contains("http_server_requests_seconds_bucket")
                    .contains("uri=\"/api/v1/fichas/{id}\"");

            assertThat(saida).doesNotContainIgnoringCase("plantad").doesNotContainIgnoringCase("zebulon")
                    .doesNotContain("@", "987654321", "test.com");
            Matcher rotas = Pattern.compile("uri=\"([^\"]*)\"").matcher(saida);
            while (rotas.find()) {
                assertThat(rotas.group(1)).doesNotMatch(".*/\\d+(/.*)?");
            }
        }
    }

    @Test
    @DisplayName("Toda rota de leitura usada tem medida, nas dez faixas, e o teto de rotas passa do total")
    void todasAsRotasMedidas() throws Exception {
        var mapeadas = rotas.getHandlerMethods().keySet();
        long total = mapeadas.stream().flatMap(r -> r.getPatternValues().stream()).distinct().count();
        // A folga é dos rótulos que não são rota: /**, UNKNOWN, REDIRECTION e afins
        assertThat(ambiente.getRequiredProperty("management.metrics.web.server.max-uri-tags", Long.class))
                .as("teto de rotas medidas, com %d rotas no sistema", total)
                .isGreaterThanOrEqualTo(total + 20);

        List<String> leituras = mapeadas.stream()
                .filter(r -> r.getMethodsCondition().getMethods().contains(RequestMethod.GET))
                .flatMap(r -> r.getPatternValues().stream()).distinct()
                .filter(rota -> !rota.equals("/api/v1/eventos"))
                .toList();
        String cookie = entrar(usuario("Leitor"));
        for (String rota : leituras) {
            chamar(rota.replaceAll("\\{[^}]+}", "1"), cookie);
        }

        String saida = ler();
        assertThat(leituras).hasSizeGreaterThan(100)
                .allSatisfy(rota -> assertThat(saida).contains("uri=\"" + rota + "\""));
        List<String> pedidos = saida.lines().filter(l -> l.startsWith("http_server_requests_seconds")).toList();
        assertThat(pedidos.stream().filter(l -> l.contains("uri=\"/api/public/health\"") && l.contains("_bucket{"))
                .map(l -> l.replaceAll(".*[{,]le=\"([^\"]+)\".*", "$1")))
                .containsExactly("0.025", "0.05", "0.1", "0.2", "0.3", "0.5", "1.0", "2.0", "5.0", "10.0", "+Inf");
        System.out.printf("METRICAS rotas=%d leituras=%d series_de_pedidos=%d series_de_pedidos_em_andamento=%d "
                        + "series_no_total=%d bytes=%d%n", total, leituras.size(), pedidos.size(),
                saida.lines().filter(l -> l.startsWith("http_server_requests_active")).count(),
                saida.lines().filter(l -> !l.startsWith("#")).count(), saida.length());
    }

    private void enviarImagem(Long fichaId, String cookie, byte[] conteudo) throws Exception {
        var corpo = new java.io.ByteArrayOutputStream();
        corpo.write(("--x\r\nContent-Disposition: form-data; name=\"tipoImagem\"\r\n\r\nGALERIA\r\n"
                + "--x\r\nContent-Disposition: form-data; name=\"arquivo\"; filename=\"zebulon-plantado.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        corpo.write(conteudo);
        corpo.write("\r\n--x--\r\n".getBytes(StandardCharsets.UTF_8));
        http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/v1/fichas/" + fichaId + "/imagens"))
                        .header("Cookie", cookie).header("Content-Type", "multipart/form-data; boundary=x")
                        .POST(HttpRequest.BodyPublishers.ofByteArray(corpo.toByteArray())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static double valor(String saida, String nome, String rotulo) {
        return saida.lines()
                .filter(l -> l.startsWith(nome + "{") && l.contains(rotulo))
                .mapToDouble(l -> Double.parseDouble(l.substring(l.lastIndexOf(' ') + 1)))
                .findFirst().orElseThrow(() -> new AssertionError("sem a medida " + nome + " " + rotulo));
    }
}
