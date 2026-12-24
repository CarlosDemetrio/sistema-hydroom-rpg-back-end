package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.exception.ServicoNaoConfiguradoException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * Produção: o R2 pela API compatível com S3, com chave só deste balde.
 *
 * <p>Sem as quatro variáveis o sistema sobe normalmente e só o envio responde 503.</p>
 *
 * <p>Opções do cliente conforme developers.cloudflare.com/r2/examples/aws/aws-sdk-java:
 * região "auto", balde no caminho e envio sem blocos. As somas de verificação extras do SDK
 * ficam só para quando a operação exige.</p>
 */
@Slf4j
@Component
@Profile("prod")
public class ImagensNoR2 implements ArmazenamentoImagens {

    static final String SEM_CONFIGURACAO = "Envio de imagens ainda não configurado";

    private final String balde;
    private final S3Client s3;

    public ImagensNoR2(@Value("${app.imagens.r2.endpoint:}") String endpoint,
                       @Value("${app.imagens.r2.bucket:}") String balde,
                       @Value("${app.imagens.r2.chave:}") String chave,
                       @Value("${app.imagens.r2.segredo:}") String segredo) {
        this.balde = balde.strip();
        this.s3 = criarCliente(endpoint.strip(), this.balde, chave.strip(), segredo.strip());
    }

    private static S3Client criarCliente(String endpoint, String balde, String chave, String segredo) {
        if (endpoint.isEmpty() || balde.isEmpty() || chave.isEmpty() || segredo.isEmpty()) {
            log.warn("R2 sem configuração: o envio de imagens fica desligado");
            return null;
        }
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("http://")) {
            log.error("R2_ENDPOINT precisa começar com https://; o envio de imagens fica desligado");
            return null;
        }
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(chave, segredo)))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .chunkedEncodingEnabled(false)
                        .build())
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(3))
                        .socketTimeout(Duration.ofSeconds(10)))
                // STANDARD: até 3 tentativas, com espera curta entre elas
                .overrideConfiguration(o -> o
                        .retryStrategy(RetryMode.STANDARD)
                        .apiCallAttemptTimeout(Duration.ofSeconds(15))
                        .apiCallTimeout(Duration.ofSeconds(40)))
                .build();
    }

    @Override
    public void guardar(String chave, byte[] conteudo) {
        if (s3 == null) {
            throw new ServicoNaoConfiguradoException(SEM_CONFIGURACAO);
        }
        try {
            s3.putObject(p -> p.bucket(balde).key(chave).contentType(ArquivoDeImagem.tipoDe(conteudo)),
                    RequestBody.fromBytes(conteudo));
        } catch (SdkException e) {
            log.error("Falha ao gravar a imagem {} no R2: {}", chave, e.getMessage());
            throw new ExternalServiceException(FALHA_AO_ENVIAR);
        }
    }

    @Override
    public Optional<Aberto> abrir(String chave) {
        if (s3 == null) {
            throw new ExternalServiceException(FALHA_AO_ABRIR);
        }
        try {
            ResponseInputStream<GetObjectResponse> fluxo = s3.getObject(p -> p.bucket(balde).key(chave));
            return Optional.of(new Aberto(fluxo, fluxo.response().contentLength()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (SdkException e) {
            log.error("Falha ao ler a imagem {} do R2: {}", chave, e.getMessage());
            throw new ExternalServiceException(FALHA_AO_ABRIR);
        }
    }

    @Override
    public void apagar(String chave) {
        if (s3 == null) {
            log.error("R2 sem configuração: o arquivo {} ficou no balde", chave);
            return;
        }
        try {
            s3.deleteObject(p -> p.bucket(balde).key(chave));
        } catch (SdkException e) {
            log.error("Falha ao apagar a imagem {} do R2: {}", chave, e.getMessage());
        }
    }

    @PreDestroy
    void fechar() {
        if (s3 != null) {
            s3.close();
        }
    }
}
