package br.com.hydroom.rpg.fichacontrolador.exception;

/**
 * Entrada recusada, com mensagem nossa que pode ser mostrada a quem usa.
 * A {@link IllegalArgumentException} comum pode vir de biblioteca: a mensagem dela não sai na resposta.
 */
public class DadosInvalidosException extends IllegalArgumentException {

    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }

    public DadosInvalidosException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
