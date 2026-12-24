package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.exception.GlobalExceptionHandler;
import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("CloudinaryUploadService - falhas do upload")
class CloudinaryUploadServiceTest {

    /** Sem credenciais, o cliente real lança IllegalArgumentException antes de sair para a rede. */
    private final CloudinaryUploadService service = new CloudinaryUploadService(new Cloudinary());

    @Test
    @DisplayName("Falha do cliente Cloudinary vira erro de serviço externo (502)")
    void clienteSemCredenciais_viraErroDeServicoExterno() {
        var arquivo = new MockMultipartFile("arquivo", "a.png", "image/png", new byte[]{1});

        assertThatThrownBy(() -> service.upload(arquivo, "pasta"))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessage("Não foi possível enviar a imagem agora. Tente de novo mais tarde.");
    }

    @Test
    @DisplayName("Tipo não permitido continua sendo erro de validação")
    void tipoInvalido_continuaSendoValidacao() {
        var arquivo = new MockMultipartFile("arquivo", "a.txt", "text/plain", new byte[]{1});

        assertThatThrownBy(() -> service.upload(arquivo, "pasta"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Tipo de arquivo não permitido");
    }

    @Test
    @DisplayName("Falha de rede usa a mesma mensagem, sem texto do cliente")
    void falhaDeRede_naoRepassaMensagemDoCliente() throws IOException {
        MultipartFile arquivo = mock(MultipartFile.class);
        when(arquivo.getContentType()).thenReturn("image/png");
        when(arquivo.getBytes()).thenThrow(new IOException("detalhe interno"));

        assertThatThrownBy(() -> service.upload(arquivo, "pasta"))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessage("Não foi possível enviar a imagem agora. Tente de novo mais tarde.")
                .hasNoCause();
    }

    @Test
    @DisplayName("Resposta 502 mostra a mensagem escrita pelo serviço")
    void resposta502_mostraMensagemDaExcecao() {
        var resposta = new GlobalExceptionHandler().handleExternalServiceException(
                new ExternalServiceException("Mensagem nossa."), new MockHttpServletRequest());

        assertThat(resposta.getStatusCode().value()).isEqualTo(502);
        assertThat(resposta.getBody().getMessage()).isEqualTo("Mensagem nossa.");
    }
}
