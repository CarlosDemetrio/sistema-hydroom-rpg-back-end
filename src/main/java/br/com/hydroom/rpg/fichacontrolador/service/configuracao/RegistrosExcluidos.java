package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.*;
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

    /** Só estas fazem o cadastro voltar ao registro excluído. */
    private static final List<String> IDENTIDADE = List.of("nome", "nivel");

    /** Chaves únicas que um excluído não pode continuar segurando. */
    private static final List<String> SIGLAS = List.of("abreviacao", "sigla");

    /** Sub-registros que pertencem à configuração, como {@code tabela.coluna_do_dono}. */
    private static final Map<Class<?>, List<String>> FILHOS = Map.of(
            AptidaoConfig.class, List.of("aptidao_requisitos.aptidao_config_id"),
            ItemConfig.class, List.of("item_efeitos.item_config_id", "item_requisitos.item_config_id"),
            KitConfig.class, List.of("kit_item.kit_id"),
            VantagemConfig.class, List.of("vantagem_efeito.vantagem_config_id", "vantagem_pre_requisitos.vantagem_id",
                    "ficha_item_dadivas.vantagem_alvo_id"),
            ClassePersonagem.class, List.of("classe_bonus.classe_id", "classe_aptidao_bonus.classe_id",
                    "classe_pontos_config.classe_personagem_id", "classe_vantagem_predefinida.classe_personagem_id",
                    "classe_equipamentos_iniciais.classe_id", "dinheiro_inicial.classe_id"),
            Raca.class, List.of("raca_bonus_atributos.raca_id", "raca_classes_permitidas.raca_id",
                    "raca_pontos_config.raca_id", "raca_vantagem_predefinida.raca_id",
                    "raca_equipamentos_iniciais.raca_id", "dinheiro_inicial.raca_id"),
            NpcDificuldadeConfig.class, List.of("npc_dificuldade_atributo.npc_dificuldade_config_id"),
            CompanheiroModeloConfig.class, List.of("companheiro_modelo_atributo.companheiro_modelo_config_id"),
            CondicaoConfig.class, List.of("condicao_efeitos.condicao_config_id",
                    "ficha_condicoes.condicao_config_id", "ficha_item_dadivas.condicao_alvo_id"),
            HabilidadeConfig.class, List.of("ficha_item_dadivas.habilidade_alvo_id"));

    private final EntityManager entityManager;

    /**
     * Se há um excluído com o mesmo nome ou nível, restaura-o com os dados novos, sem os
     * sub-registros antigos. Sigla presa em outro excluído é liberada.
     *
     * @return o registro restaurado, ou {@code null} se não havia
     */
    @SuppressWarnings("unchecked")
    public <T extends BaseEntity & ConfiguracaoEntity> T restaurar(T nova) {
        Class<T> tipo = (Class<T>) nova.getClass();
        String tabela = tipo.getAnnotation(Table.class).name();
        BeanWrapperImpl campos = new BeanWrapperImpl(nova);
        Long restaurado = null;

        for (String chave : IDENTIDADE) {
            List<Number> ids = excluidosCom(tabela, nova, campos, chave);
            if (!ids.isEmpty()) {
                restaurado = ids.get(0).longValue();
                break;
            }
        }
        for (String chave : SIGLAS) {
            for (Number id : excluidosCom(tabela, nova, campos, chave)) {
                if (restaurado == null || restaurado != id.longValue()) {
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

        for (String filho : FILHOS.getOrDefault(tipo, List.of())) {
            String[] partes = filho.split("\\.");
            entityManager.createNativeQuery("delete from " + partes[0] + " where " + partes[1] + " = ?1")
                    .setParameter(1, restaurado)
                    .executeUpdate();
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

    /**
     * Na edição: tira o nome, o nível e a sigla dos excluídos que os segurariam. O registro
     * editado continua sendo ele mesmo, então aqui nada é restaurado.
     */
    public <T extends BaseEntity & ConfiguracaoEntity> void liberar(T atualizada) {
        String tabela = atualizada.getClass().getAnnotation(Table.class).name();
        BeanWrapperImpl campos = new BeanWrapperImpl(atualizada);
        liberar(tabela, atualizada, campos, "nome", "concat('~', id)");
        liberar(tabela, atualizada, campos, "nivel", "1000000 + id");
        SIGLAS.forEach(chave -> liberar(tabela, atualizada, campos, chave, "concat('~', mod(id, 10000))"));
    }

    private <T extends BaseEntity & ConfiguracaoEntity> void liberar(
            String tabela, T atualizada, BeanWrapperImpl campos, String chave, String novoValor) {
        for (Number id : excluidosCom(tabela, atualizada, campos, chave)) {
            entityManager.createNativeQuery("update " + tabela + " set " + chave + " = " + novoValor + " where id = ?1")
                    .setParameter(1, id.longValue())
                    .executeUpdate();
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends BaseEntity & ConfiguracaoEntity> List<Number> excluidosCom(
            String tabela, T nova, BeanWrapperImpl campos, String chave) {
        if (!campos.isReadableProperty(chave) || campos.getPropertyValue(chave) == null) {
            return List.of();
        }
        Object valor = campos.getPropertyValue(chave);
        String igual = valor instanceof String ? "lower(" + chave + ") = lower(?2)" : chave + " = ?2";
        return entityManager.createNativeQuery(
                        "select id from " + tabela + " where jogo_id = ?1 and deleted_at is not null and " + igual)
                .setParameter(1, nova.getJogo().getId())
                .setParameter(2, valor)
                .getResultList();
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
