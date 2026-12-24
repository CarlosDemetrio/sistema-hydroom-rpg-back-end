package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagensNoR2;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** O servidor falso faz o papel do Worker que atende http://imagens.r2 dentro do container. */
@DisplayName("Imagens no R2, pelo Worker")
class ImagensNoR2Test {

    private final Map<String, byte[]> bucket = new ConcurrentHashMap<>();
    private HttpServer worker;
    private ImagensNoR2 imagens;

    @BeforeEach
    void setUp() throws IOException {
        worker = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        worker.createContext("/", troca -> {
            String chave = troca.getRequestURI().getPath().substring(1);
            byte[] corpo = troca.getRequestBody().readAllBytes();
            byte[] saida = null;
            int status = 204;
            switch (troca.getRequestMethod()) {
                case "PUT" -> bucket.put(chave, corpo);
                case "DELETE" -> bucket.remove(chave);
                default -> {
                    saida = bucket.get(chave);
                    status = saida == null ? 404 : 200;
                }
            }
            troca.sendResponseHeaders(status, saida == null ? -1 : saida.length);
            if (saida != null) {
                troca.getResponseBody().write(saida);
            }
            troca.close();
        });
        worker.start();
        imagens = new ImagensNoR2("http://127.0.0.1:" + worker.getAddress().getPort());
    }

    @AfterEach
    void parar() {
        worker.stop(0);
    }

    @Test
    @DisplayName("Guarda, abre e apaga pela chave")
    void guardaAbreEApaga() {
        imagens.guardar("rpg-fichas/1/fichas/2/abc", new byte[]{1, 2, 3});
        assertThat(imagens.abrir("rpg-fichas/1/fichas/2/abc")).hasValue(new byte[]{1, 2, 3});

        imagens.apagar("rpg-fichas/1/fichas/2/abc");
        assertThat(imagens.abrir("rpg-fichas/1/fichas/2/abc")).isEmpty();
    }

    @Test
    @DisplayName("Falha no envio vira erro de serviço externo; falha ao apagar não interrompe")
    void falhas() {
        worker.stop(0);

        assertThatThrownBy(() -> imagens.guardar("a", new byte[]{1}))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessage("Não foi possível enviar a imagem agora. Tente de novo mais tarde.");
        assertThatThrownBy(() -> imagens.abrir("a")).isInstanceOf(ExternalServiceException.class);
        assertThatCode(() -> imagens.apagar("a")).doesNotThrowAnyException();
    }
}
