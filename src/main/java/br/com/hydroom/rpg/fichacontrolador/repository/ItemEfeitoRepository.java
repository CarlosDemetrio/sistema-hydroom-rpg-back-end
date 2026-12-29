package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.ItemEfeito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository para gerenciar efeitos de itens.
 */
@Repository
public interface ItemEfeitoRepository extends JpaRepository<ItemEfeito, Long> {

    @Query("select e from ItemEfeito e where e.itemConfig.id = :itemConfigId order by e.id")
    List<ItemEfeito> findByItemConfigId(Long itemConfigId);

    /** Só conta item que não foi excluído. */
    @Query("select count(e) > 0 from ItemEfeito e join e.itemConfig c where e.dadiva.vantagemAlvo.id = :vantagemId")
    boolean algumItemDaAVantagem(Long vantagemId);
}
