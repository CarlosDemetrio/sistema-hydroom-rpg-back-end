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
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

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

    private static final String ENDERECO_INVALIDO =
            "R2_ENDPOINT inválido (esperado https://<conta>.r2.cloudflarestorage.com); o envio de imagens fica desligado";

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
        // O endereço é digitado à mão: errado, desliga o envio em vez de impedir o sistema de subir
        try {
            URI uri = URI.create(endpoint);
            if (uri.getHost() == null || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                log.error(ENDERECO_INVALIDO);
                return null;
            }
            return cliente(uri, chave, segredo);
        } catch (RuntimeException e) {
            // Sem a mensagem da exceção: ela repete o que foi digitado
            log.error(ENDERECO_INVALIDO);
            return null;
        }
    }

    private static S3Client cliente(URI endpoint, String chave, String segredo) {
        return S3Client.builder()
                .endpointOverride(endpoint)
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
        } catch (RuntimeException e) {
            log.error("Falha ao gravar a imagem {} no R2: {}", chave, resumo(e));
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
        } catch (RuntimeException e) {
            log.error("Falha ao ler a imagem {} do R2: {}", chave, resumo(e));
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
        } catch (RuntimeException e) {
            log.error("Falha ao apagar a imagem {} do R2: {}", chave, resumo(e));
        }
    }

    /** Só o tipo e o status: a mensagem do SDK pode trazer o id da chave e a assinatura. */
    private static String resumo(RuntimeException e) {
        return e instanceof S3Exception s3e ? "HTTP " + s3e.statusCode() : e.getClass().getSimpleName();
    }

    @PreDestroy
    void fechar() {
        if (s3 != null) {
            s3.close();
        }
    }
}
