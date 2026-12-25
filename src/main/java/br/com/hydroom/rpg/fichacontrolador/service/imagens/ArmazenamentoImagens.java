package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;

import java.io.InputStream;
import java.util.Optional;

/** Onde ficam os arquivos das imagens. Em produção é o R2; fora dela, uma pasta. */
public interface ArmazenamentoImagens {

    String FALHA_AO_ENVIAR = "Não foi possível enviar a imagem agora. Tente de novo mais tarde.";
    String FALHA_AO_ABRIR = "Não foi possível abrir a imagem agora. Tente de novo mais tarde.";

    /** Arquivo aberto para leitura em fluxo; quem recebe fecha. */
    record Aberto(InputStream fluxo, long tamanho) {
    }

    /** @throws ExternalServiceException se não gravar */
    void guardar(String chave, byte[] conteudo);

    Optional<Aberto> abrir(String chave);

    /** Falha só vai para o log: o registro da imagem é apagado de qualquer forma. */
    void apagar(String chave);
}
