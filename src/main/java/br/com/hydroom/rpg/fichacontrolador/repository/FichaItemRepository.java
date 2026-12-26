package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FichaItemRepository extends JpaRepository<FichaItem, Long> {

    /**
     * Busca itens da ficha com JOIN FETCH em itemConfig, tipo e raridade do item.
     * Evita N+1 sem causar MultipleBagFetchException (carrega apenas raridade/tipo, não efeitos/requisitos).
     */
    @Query("""
        SELECT fi FROM FichaItem fi
        LEFT JOIN FETCH fi.itemConfig ic
        LEFT JOIN FETCH ic.raridade
        LEFT JOIN FETCH ic.tipo
        LEFT JOIN FETCH fi.raridade
        WHERE fi.ficha.id = :fichaId
        ORDER BY fi.equipado DESC, fi.nome
        """)
    List<FichaItem> findByFichaIdWithDetails(@Param("fichaId") Long fichaId);

    List<FichaItem> findByFichaId(Long fichaId);

    /**
     * Busca os itens equipados da ficha com o ItemConfig.
     * Os efeitos ficam para carga sob demanda, dentro da transação: com JOIN FETCH, dois itens
     * do mesmo ItemConfig duplicam a lista compartilhada e o bônus dobra.
     * Usado pelo FichaService ao recalcular para aplicar efeitos de equipamentos.
     */
    @Query("""
        SELECT fi FROM FichaItem fi
        LEFT JOIN FETCH fi.itemConfig
        WHERE fi.ficha.id = :fichaId
          AND fi.equipado = true
        """)
    List<FichaItem> findEquipadosWithEfeitos(@Param("fichaId") Long fichaId);

    /** Traz de volta a linha que o gasto tirou. Nativa: a removida é invisível às demais. */
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE ficha_itens SET deleted_at = NULL, quantidade = :quantidade "
            + "WHERE id = :itemId AND ficha_id = :fichaId", nativeQuery = true)
    int restaurar(@Param("itemId") Long itemId, @Param("fichaId") Long fichaId,
                  @Param("quantidade") int quantidade);
}
