package br.com.hydroom.rpg.fichacontrolador.service.ia;

import lombok.Getter;

/** Recusa de um campo da operação; o {@link PropostaService} acrescenta o número dela. */
@Getter
class CampoRecusadoException extends RuntimeException {

    /** Nulo quando a recusa não é de um campo só. */
    private final String campo;
    private final String comoCorrigir;

    CampoRecusadoException(String campo, String motivo, String comoCorrigir) {
        super(motivo);
        this.campo = campo;
        this.comoCorrigir = comoCorrigir;
    }
}
