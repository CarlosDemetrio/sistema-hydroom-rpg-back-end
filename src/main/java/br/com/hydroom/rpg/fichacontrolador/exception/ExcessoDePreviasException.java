package br.com.hydroom.rpg.fichacontrolador.exception;

/** Já há prévias demais rodando: 429. */
public class ExcessoDePreviasException extends RuntimeException {

    public ExcessoDePreviasException(String mensagem) {
        super(mensagem);
    }
}
