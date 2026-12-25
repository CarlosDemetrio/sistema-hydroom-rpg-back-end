package br.com.hydroom.rpg.fichacontrolador.mapper;

import jakarta.persistence.EntityNotFoundException;
import org.hibernate.ObjectNotFoundException;
import org.hibernate.proxy.HibernateProxy;

import java.util.function.Function;

/** Lê um campo de uma referência que pode já ter sido excluída, em jogos antigos. */
public final class ReferenciaExcluida {

    public static final String TEXTO = "(excluído)";

    private ReferenciaExcluida() {}

    /**
     * Id da referência sem carregá-la. Depois de uma leitura que não achou a linha, o proxy passa
     * a lançar até no {@code getId()}; o identificador guardado nele continua valendo.
     */
    public static <T> Long id(T referencia, Function<T, Long> getId) {
        if (referencia == null) {
            return null;
        }
        if (referencia instanceof HibernateProxy proxy) {
            return (Long) proxy.getHibernateLazyInitializer().getIdentifier();
        }
        return getId.apply(referencia);
    }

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
