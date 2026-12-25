package br.com.hydroom.rpg.fichacontrolador.exception;

/** Função que depende de configuração que o servidor não recebeu. Mapeada para HTTP 503. */
public class ServicoNaoConfiguradoException extends RuntimeException {

    public ServicoNaoConfiguradoException(String message) {
        super(message);
    }
}
