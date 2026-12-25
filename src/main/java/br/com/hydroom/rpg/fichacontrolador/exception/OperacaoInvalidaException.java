package br.com.hydroom.rpg.fichacontrolador.exception;

import lombok.Getter;

import java.util.Map;

/** Uma operação do lote foi recusada: 422 com o número dela (a partir de 1), o campo e como corrigir. */
@Getter
public class OperacaoInvalidaException extends CampoForaDaRegraException {

    private final int numero;
    /** Nulo quando a recusa não é de um campo só. */
    private final String campo;
    private final String motivo;
    private final String comoCorrigir;

    public OperacaoInvalidaException(int numero, String campo, String motivo, String comoCorrigir) {
        super("Operação " + numero + (campo == null ? "" : ", campo " + campo) + ": " + comPonto(motivo)
                        + " " + comPonto(comoCorrigir),
                Map.of("operacoes[" + numero + "]" + (campo == null ? "" : "." + campo), motivo));
        this.numero = numero;
        this.campo = campo;
        this.motivo = motivo;
        this.comoCorrigir = comoCorrigir;
    }

    private static String comPonto(String frase) {
        return frase.matches("(?s).*[.!?]$") ? frase : frase + ".";
    }
}
