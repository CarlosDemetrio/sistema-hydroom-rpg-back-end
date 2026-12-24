package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/**
 * Produção. O endereço imagens.r2 só existe dentro do container: o Worker intercepta e usa o
 * bucket (infra/cloudflare). Por isso é http e não há chave nenhuma.
 */
@Slf4j
@Component
@Profile("prod")
public class ImagensNoR2 implements ArmazenamentoImagens {

    private final String endereco;
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public ImagensNoR2(@Value("${app.imagens.r2-url:http://imagens.r2}") String endereco) {
        this.endereco = endereco;
    }

    @Override
    public void guardar(String chave, byte[] conteudo) {
        HttpResponse<byte[]> resposta = chamar("PUT", chave,
                HttpRequest.BodyPublishers.ofByteArray(conteudo), FALHA_AO_ENVIAR);
        exigirSucesso(resposta, chave, FALHA_AO_ENVIAR);
    }

    @Override
    public Optional<byte[]> abrir(String chave) {
        HttpResponse<byte[]> resposta = chamar("GET", chave, HttpRequest.BodyPublishers.noBody(), FALHA_AO_ABRIR);
        if (resposta.statusCode() == 404) {
            return Optional.empty();
        }
        exigirSucesso(resposta, chave, FALHA_AO_ABRIR);
        return Optional.of(resposta.body());
    }

    @Override
    public void apagar(String chave) {
        try {
            exigirSucesso(chamar("DELETE", chave, HttpRequest.BodyPublishers.noBody(), "apagar"), chave, "apagar");
        } catch (ExternalServiceException e) {
            log.error("Falha ao apagar a imagem {} do R2", chave);
        }
    }

    private HttpResponse<byte[]> chamar(String metodo, String chave, HttpRequest.BodyPublisher corpo, String mensagem) {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(endereco + "/" + chave))
                .timeout(Duration.ofSeconds(30))
                .method(metodo, corpo)
                .build();
        try {
            return http.send(pedido, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            log.error("Falha de comunicação com o R2 ({} {}): {}", metodo, chave, e.getClass().getSimpleName());
            throw new ExternalServiceException(mensagem);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException(mensagem);
        }
    }

    private void exigirSucesso(HttpResponse<?> resposta, String chave, String mensagem) {
        if (resposta.statusCode() / 100 != 2) {
            log.error("R2 respondeu {} para {}", resposta.statusCode(), chave);
            throw new ExternalServiceException(mensagem);
        }
    }
}
