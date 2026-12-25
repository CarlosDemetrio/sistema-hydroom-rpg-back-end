package br.com.hydroom.rpg.fichacontrolador.exception;

import jakarta.validation.ConstraintViolationException;
import org.apache.tomcat.util.http.fileupload.FileUploadException;
import org.apache.tomcat.util.http.fileupload.MultipartStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.multipart.MultipartException;

import java.io.EOFException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Falha nossa se distingue da falha de quem pede")
class FalhaNossaNoLogTest {

    private final GlobalExceptionHandler tratador = new GlobalExceptionHandler();
    private final MockHttpServletRequest pedido = new MockHttpServletRequest("POST", "/api/v1/x");

    private int statusDoEnvio(Throwable causa) {
        return tratador.handleEnvioDeArquivo(new MultipartException("falhou", causa), pedido)
                .getStatusCode().value();
    }

    @Test
    @DisplayName("disco cheio durante a gravação do envio é 500")
    void discoCheio() {
        assertThat(statusDoEnvio(new FileUploadException("x", new IOException("No space left on device"))))
                .isEqualTo(500);
    }

    @Test
    @DisplayName("arquivo malformado, conexão cortada ou formato errado é 400")
    void culpaDeQuemEnvia() {
        assertThat(statusDoEnvio(new FileUploadException("x", new MultipartStream.MalformedStreamException("fim"))))
                .isEqualTo(400);
        assertThat(statusDoEnvio(new IOException(new EOFException()))).isEqualTo(400);
        assertThat(statusDoEnvio(new FileUploadException("sem boundary"))).isEqualTo(400);
        assertThat(statusDoEnvio(null)).isEqualTo(400);
    }

    @Test
    @DisplayName("falha ao ler o arquivo recebido é 500 com código")
    void leituraDoTemporario(CapturedOutput log) {
        var resposta = tratador.handleLeituraOuEscrita(new UncheckedIOException(new IOException("disco")), pedido);

        assertThat(resposta.getStatusCode().value()).isEqualTo(500);
        assertThat(resposta.getBody().getMessage()).contains("(código ");
        assertThat(log.getAll()).contains("java.io.UncheckedIOException");
    }

    @Test
    @DisplayName("violação ao gravar vai para o log com a pilha e continua 400")
    void violacaoComPilha(CapturedOutput log) {
        var resposta = tratador.handleEntidadeInvalida(
                new ConstraintViolationException("recusado", Set.of()), pedido);

        assertThat(resposta.getStatusCode().value()).isEqualTo(400);
        assertThat(log.getAll()).contains("jakarta.validation.ConstraintViolationException")
                .contains("\tat " + getClass().getName());
    }
}
