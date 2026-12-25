package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.RacaEquipamentoInicial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RacaEquipamentoInicialRepository extends JpaRepository<RacaEquipamentoInicial, Long> {

    List<RacaEquipamentoInicial> findByRacaId(Long racaId);

    @Query("SELECT r FROM RacaEquipamentoInicial r WHERE r.raca.id = :racaId ORDER BY r.id")
    List<RacaEquipamentoInicial> findByRacaIdWithItems(@Param("racaId") Long racaId);

    /** As de várias raças numa consulta, na ordem de {@code findByRacaIdWithItems}. */
    @Query("SELECT r FROM RacaEquipamentoInicial r WHERE r.raca.id IN :ids ORDER BY r.id")
    List<RacaEquipamentoInicial> findDeVarios(@Param("ids") List<Long> ids);

    /** Só as linhas com item que ainda existe: o JOIN esconde a de item excluído. */
    @Query("""
        SELECT r FROM RacaEquipamentoInicial r
        JOIN FETCH r.itemConfig ic
        JOIN FETCH ic.raridade
        JOIN FETCH ic.tipo
        WHERE r.raca.id = :racaId
        ORDER BY r.id
        """)
    List<RacaEquipamentoInicial> findDoKit(@Param("racaId") Long racaId);
}
