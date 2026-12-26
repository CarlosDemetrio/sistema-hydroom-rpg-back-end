package br.com.hydroom.rpg.fichacontrolador.service.conflito;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.function.IntUnaryOperator;

/** O sorteio da luta: recebe as faces e devolve de 1 até elas. */
@Component
public class DadoDoConflito implements IntUnaryOperator {

    private final SecureRandom sorteio = new SecureRandom();

    @Override
    public int applyAsInt(int faces) {
        return sorteio.nextInt(faces) + 1;
    }
}
