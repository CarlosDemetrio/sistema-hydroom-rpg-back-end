package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;

/** Desenvolvimento e testes. As chaves são criadas pelo servidor, nunca pelo usuário. */
@Slf4j
@Component
@Profile("!prod")
public class ImagensEmPasta implements ArmazenamentoImagens {

    private final Path pasta;

    public ImagensEmPasta(@Value("${app.imagens.pasta:${java.io.tmpdir}/ficha-imagens}") Path pasta) {
        this.pasta = pasta;
    }

    @Override
    public void guardar(String chave, byte[] conteudo) {
        try {
            Path destino = pasta.resolve(chave);
            Files.createDirectories(destino.getParent());
            Files.write(destino, conteudo);
        } catch (IOException e) {
            log.error("Falha ao gravar a imagem {}", chave, e);
            throw new ExternalServiceException(FALHA_AO_ENVIAR);
        }
    }

    @Override
    public Optional<Aberto> abrir(String chave) {
        try {
            Path arquivo = pasta.resolve(chave);
            long tamanho = Files.size(arquivo);
            return Optional.of(new Aberto(Files.newInputStream(arquivo), tamanho));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            log.error("Falha ao ler a imagem {}", chave, e);
            throw new ExternalServiceException(FALHA_AO_ABRIR);
        }
    }

    @Override
    public void apagar(String chave) {
        try {
            Files.deleteIfExists(pasta.resolve(chave));
        } catch (IOException e) {
            log.error("Falha ao apagar a imagem {}", chave, e);
        }
    }
}
