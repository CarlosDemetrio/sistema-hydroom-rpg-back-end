package br.com.hydroom.rpg.fichacontrolador.mapper;

import jakarta.persistence.EntityNotFoundException;
import org.hibernate.ObjectNotFoundException;
import org.hibernate.proxy.HibernateProxy;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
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

    /** As linhas na ordem do cadastro do que cada uma aponta, depois pelo id; o excluído fica no fim. */
    public static <L, T> List<L> emOrdem(Collection<L> linhas, Function<L, T> referencia,
                                         Function<T, Integer> ordem, Function<L, Long> id) {
        if (linhas == null) {
            return null;
        }
        Function<L, Integer> posicao = linha -> {
            try {
                return ordem.apply(referencia.apply(linha));
            } catch (EntityNotFoundException | ObjectNotFoundException e) {
                return null;
            }
        };
        return linhas.stream()
                .sorted(Comparator.comparing(posicao, Comparator.nullsLast(Comparator.<Integer>naturalOrder()))
                        .thenComparing(id, Comparator.nullsLast(Comparator.<Long>naturalOrder())))
                .toList();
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
