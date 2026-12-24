package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ConfiguracaoEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.Table;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

import java.beans.PropertyDescriptor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * As chaves únicas do banco valem também para registros excluídos (soft delete), invisíveis ao JPA.
 * Cadastrar de novo o mesmo nome, sigla ou nível precisa tratar o registro que ficou.
 */
@Component
@RequiredArgsConstructor
public class RegistrosExcluidos {

    /** Na ordem de preferência para escolher qual restaurar. */
    private static final List<String> CHAVES = List.of("nome", "nivel", "abreviacao", "sigla");

    private final EntityManager entityManager;

    /**
     * Se há um excluído com o mesmo nome, nível ou sigla, restaura-o com os dados novos.
     *
     * @return o registro restaurado, ou {@code null} se não havia
     */
    @SuppressWarnings("unchecked")
    public <T extends BaseEntity & ConfiguracaoEntity> T restaurar(T nova) {
        Class<T> tipo = (Class<T>) nova.getClass();
        String tabela = tipo.getAnnotation(Table.class).name();
        BeanWrapperImpl campos = new BeanWrapperImpl(nova);
        Long restaurado = null;

        for (String chave : CHAVES) {
            if (!campos.isReadableProperty(chave) || campos.getPropertyValue(chave) == null) {
                continue;
            }
            Object valor = campos.getPropertyValue(chave);
            String igual = valor instanceof String ? "lower(" + chave + ") = lower(?2)" : chave + " = ?2";
            List<Number> ids = entityManager.createNativeQuery(
                            "select id from " + tabela + " where jogo_id = ?1 and deleted_at is not null and " + igual)
                    .setParameter(1, nova.getJogo().getId())
                    .setParameter(2, valor)
                    .getResultList();
            for (Number id : ids) {
                if (restaurado == null) {
                    restaurado = id.longValue();
                } else if (restaurado != id.longValue() && (chave.equals("sigla") || chave.equals("abreviacao"))) {
                    // Outro excluído ainda segura a sigla: libera para o registro restaurado.
                    entityManager.createNativeQuery(
                                    "update " + tabela + " set " + chave + " = concat('~', mod(id, 10000)) where id = ?1")
                            .setParameter(1, id.longValue())
                            .executeUpdate();
                }
            }
        }
        if (restaurado == null) {
            return null;
        }

        entityManager.createNativeQuery("update " + tabela + " set deleted_at = null where id = ?1")
                .setParameter(1, restaurado)
                .executeUpdate();
        T existente = entityManager.find(tipo, restaurado);
        existente.restore();

        List<String> preservar = new ArrayList<>(
                List.of("id", "createdAt", "updatedAt", "createdBy", "updatedBy", "deletedAt"));
        Arrays.stream(BeanUtils.getPropertyDescriptors(tipo))
                .filter(p -> Collection.class.isAssignableFrom(p.getPropertyType()))
                .map(PropertyDescriptor::getName)
                .forEach(preservar::add);
        BeanUtils.copyProperties(nova, existente, preservar.toArray(String[]::new));
        return existente;
    }

    /** Para sub-registros que ninguém referencia: apaga de vez o excluído que ocuparia a chave. */
    public void apagar(String tabela, Map<String, Object> chave) {
        Map<String, Object> ordenada = new LinkedHashMap<>(chave);
        StringBuilder sql = new StringBuilder("delete from " + tabela + " where deleted_at is not null");
        int posicao = 0;
        for (String coluna : ordenada.keySet()) {
            sql.append(" and ").append(coluna).append(" = ?").append(++posicao);
        }
        Query query = entityManager.createNativeQuery(sql.toString());
        posicao = 0;
        for (Object valor : ordenada.values()) {
            query.setParameter(++posicao, valor);
        }
        query.executeUpdate();
    }
}
