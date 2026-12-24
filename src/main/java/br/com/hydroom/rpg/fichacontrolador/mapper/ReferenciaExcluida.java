package br.com.hydroom.rpg.fichacontrolador.mapper;

import jakarta.persistence.EntityNotFoundException;
import org.hibernate.ObjectNotFoundException;

import java.util.function.Function;

/** Lê um campo de uma referência que pode já ter sido excluída, em jogos antigos. */
public final class ReferenciaExcluida {

    public static final String TEXTO = "(excluído)";

    private ReferenciaExcluida() {}

    public static <T> String ler(T referencia, Function<T, String> campo) {
        if (referencia == null) {
            return null;
        }
        try {
            return campo.apply(referencia);
        } catch (EntityNotFoundException | ObjectNotFoundException e) {
            return TEXTO;
        }
    }
}
