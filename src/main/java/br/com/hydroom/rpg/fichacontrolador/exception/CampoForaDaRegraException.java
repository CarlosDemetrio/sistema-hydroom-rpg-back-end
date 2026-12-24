package br.com.hydroom.rpg.fichacontrolador.exception;

import java.util.Map;

/** Valor bem formado que uma regra do jogo recusa: 422 com a chave de cada campo. */
public class CampoForaDaRegraException extends ValidationException {

    public CampoForaDaRegraException(String message, Map<String, String> errors) {
        super(message, errors);
    }
}
