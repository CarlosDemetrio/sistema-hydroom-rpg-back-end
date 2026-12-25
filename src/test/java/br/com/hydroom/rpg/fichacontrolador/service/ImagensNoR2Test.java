package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.exception.ServicoNaoConfiguradoException;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagensNoR2;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** S3 falso local: nenhum teste fala com o R2 nem usa chave de verdade. */
@DisplayName("Imagens no R2, pela API S3")
class ImagensNoR2Test {

    private static final String CHAVE = "rpg-fichas/1/fichas/2/abc";

    private record Pedido(String metodo, String caminho, String autorizacao, String codificacao) {
    }

    private final Map<String, byte[]> objetos = new ConcurrentHashMap<>();
    private final List<Pedido> pedidos = new CopyOnWriteArrayList<>();
    private volatile int falhaForcada;
    private HttpServer s3;
    private ImagensNoR2 imagens;

    @BeforeEach
    void setUp() throws IOException {
        s3 = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        s3.createContext("/", troca -> {
            String caminho = troca.getRequestURI().getPath();
            byte[] corpo = troca.getRequestBody().readAllBytes();
            pedidos.add(new Pedido(troca.getRequestMethod(), caminho,
                    troca.getRequestHeaders().getFirst("Authorization"),
                    troca.getRequestHeaders().getFirst("Content-Encoding")));
            byte[] saida = null;
            int status = 200;
            if (falhaForcada != 0) {
                status = falhaForcada;
            } else {
                switch (troca.getRequestMethod()) {
                    case "PUT" -> objetos.put(caminho, corpo);
                    case "DELETE" -> {
                        objetos.remove(caminho);
                        status = 204;
                    }
                    default -> {
                        saida = objetos.get(caminho);
                        if (saida == null) {
                            status = 404;
                            saida = "<Error><Code>NoSuchKey</Code></Error>".getBytes();
                        }
                    }
                }
            }
            troca.sendResponseHeaders(status, saida == null ? -1 : saida.length);
            if (saida != null) {
                troca.getResponseBody().write(saida);
            }
            troca.close();
        });
        s3.start();
        imagens = new ImagensNoR2(endereco(), "balde", "chave-de-teste", "segredo-de-teste");
    }

    private String endereco() {
        return "http://127.0.0.1:" + s3.getAddress().getPort();
    }

    @AfterEach
    void parar() {
        s3.stop(0);
    }

    @Test
    @DisplayName("Guarda, abre em fluxo e apaga: assinado, balde no caminho e corpo sem blocos")
    void guardaAbreEApaga() throws IOException {
        imagens.guardar(CHAVE, new byte[]{1, 2, 3});

        Pedido envio = pedidos.getFirst();
        assertThat(envio.caminho()).isEqualTo("/balde/" + CHAVE);
        assertThat(envio.autorizacao()).startsWith("AWS4-HMAC-SHA256 Credential=chave-de-teste/")
                .contains("/auto/s3/");
        assertThat(envio.codificacao()).isNull();
        assertThat(objetos.get("/balde/" + CHAVE)).containsExactly(1, 2, 3);

        var aberto = imagens.abrir(CHAVE).orElseThrow();
        try (var fluxo = aberto.fluxo()) {
            assertThat(aberto.tamanho()).isEqualTo(3);
            assertThat(fluxo.readAllBytes()).containsExactly(1, 2, 3);
        }

        imagens.apagar(CHAVE);
        assertThat(imagens.abrir(CHAVE)).isEmpty();
    }

    @Test
    @DisplayName("Endereço com o esquema em maiúsculas vale")
    void esquemaEmMaiusculas() {
        var maiusculas = new ImagensNoR2(endereco().replace("http://", "HTTP://"), "balde", "c", "s");

        maiusculas.guardar("a", new byte[]{1});

        assertThat(objetos).containsKey("/balde/a");
    }

    @Test
    @DisplayName("Erro do R2: tenta de novo, o envio e a leitura falham e apagar não interrompe")
    void falhas() {
        falhaForcada = 500;

        assertThatThrownBy(() -> imagens.guardar("a", new byte[]{1}))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessage("Não foi possível enviar a imagem agora. Tente de novo mais tarde.");
        assertThat(pedidos).hasSize(3);
        assertThatThrownBy(() -> imagens.abrir("a")).isInstanceOf(ExternalServiceException.class);
        assertThatCode(() -> imagens.apagar("a")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Chave colada com quebra de linha: erro nosso, sem repetir a mensagem do SDK")
    void chaveMalformada() {
        var quebrada = new ImagensNoR2(endereco(), "balde", "chave\nde-teste", "segredo-de-teste");

        assertThatThrownBy(() -> quebrada.guardar("a", new byte[]{1}))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessage("Não foi possível enviar a imagem agora. Tente de novo mais tarde.")
                .hasNoCause();
        assertThatThrownBy(() -> quebrada.abrir("a")).isInstanceOf(ExternalServiceException.class);
        assertThatCode(() -> quebrada.apagar("a")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource(value = {
            "'', balde, c, s",
            "https://conta.exemplo, '', c, s",
            "https://conta.exemplo, balde, '', s",
            "https://conta.exemplo, balde, c, ''",
            "sem-esquema, balde, c, s",
            "https://, balde, c, s",
            "https://conta errada.r2.cloudflarestorage.com, balde, c, s",
            "https://<conta>.r2.cloudflarestorage.com, balde, c, s",
            "https://conta_errada.r2.cloudflarestorage.com, balde, c, s"
    })
    @DisplayName("Sem as quatro variáveis o sistema sobe e só o envio avisa que falta configurar")
    void semConfiguracao(String url, String balde, String chave, String segredo) {
        var semNada = new ImagensNoR2(url, balde, chave, segredo);

        assertThatThrownBy(() -> semNada.guardar("a", new byte[]{1}))
                .isInstanceOf(ServicoNaoConfiguradoException.class)
                .hasMessage("Envio de imagens ainda não configurado");
        assertThatThrownBy(() -> semNada.abrir("a")).isInstanceOf(ExternalServiceException.class);
        assertThatCode(() -> semNada.apagar("a")).doesNotThrowAnyException();
    }
}
