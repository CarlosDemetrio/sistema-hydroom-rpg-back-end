package br.com.hydroom.rpg.fichacontrolador.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Tira de um item excluído, que está voltando, os efeitos cujo alvo também foi excluído.
 * Serve a qualquer caminho que restaure item.
 */
@Component
public class EfeitosSemAlvo {

    @PersistenceContext
    private EntityManager entityManager;

    /** Devolve os nomes dos alvos que saíram. Chamar dentro da transação de quem restaura. */
    public List<String> tirarDoItem(Long itemId) {
        List<String> nomes = new ArrayList<>();
        tirar("atributo_alvo_id", "atributo_config", itemId, nomes);
        tirar("aptidao_alvo_id", "aptidao_config", itemId, nomes);
        tirar("bonus_alvo_id", "bonus_config", itemId, nomes);
        tirar("vantagem_alvo_id", "vantagem_config", itemId, nomes);
        tirar("condicao_alvo_id", "condicoes_config", itemId, nomes);
        tirar("habilidade_alvo_id", "habilidade_config", itemId, nomes);
        return nomes;
    }

    @SuppressWarnings("unchecked")
    private void tirar(String coluna, String tabela, Long itemId, List<String> nomes) {
        List<Object[]> efeitos = entityManager.createNativeQuery("select e.id, a.nome from item_efeitos e join "
                        + tabela + " a on a.id = e." + coluna
                        + " where e.item_config_id = :id and a.deleted_at is not null")
                .setParameter("id", itemId)
                .getResultList();
        for (Object[] efeito : efeitos) {
            entityManager.createNativeQuery("delete from item_efeitos where id = :id")
                    .setParameter("id", ((Number) efeito[0]).longValue())
                    .executeUpdate();
            nomes.add((String) efeito[1]);
        }
    }
}
