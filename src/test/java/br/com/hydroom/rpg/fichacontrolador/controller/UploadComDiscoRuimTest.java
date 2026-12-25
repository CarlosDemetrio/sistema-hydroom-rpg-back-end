package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** A pasta temporária apontando para um arquivo faz o servidor real falhar ao receber o envio. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.servlet.multipart.location=${user.dir}/pom.xml")
@ActiveProfiles("test")
@Import(UploadAcimaDoLimiteTest.SemLogin.class)
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Upload que falha por culpa nossa")
class UploadComDiscoRuimTest {

    @Value("${local.server.port}")
    private int porta;

    @Test
    @DisplayName("é 500, com o código no log e na resposta")
    void pastaTemporariaRuim(CapturedOutput log) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + porta + "/api/v1/fichas/1/imagens"))
                .header("Content-Type", "multipart/form-data; boundary=limite")
                .POST(HttpRequest.BodyPublishers.ofString("--limite\r\n"
                        + "Content-Disposition: form-data; name=\"arquivo\"; filename=\"foto.png\"\r\n\r\n"
                        + "xx\r\n--limite--\r\n"))
                .build();

        HttpResponse<String> response;
        try (HttpClient client = HttpClient.newHttpClient()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        }

        assertThat(response.statusCode()).isEqualTo(500);
        var codigo = Pattern.compile("Erro interno do servidor \\(código ([0-9A-F]{8})\\)").matcher(response.body());
        assertThat(codigo.find()).as(response.body()).isTrue();
        assertThat(log.getAll()).contains("[" + codigo.group(1) + "]").contains("MultipartException");
    }
}
