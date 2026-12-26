package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.AptidaoRequisito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AptidaoRequisitoRepository extends JpaRepository<AptidaoRequisito, Long> {

    String COM_ALVOS = "SELECT p FROM AptidaoRequisito p "
            + "LEFT JOIN FETCH p.requisito LEFT JOIN FETCH p.raca LEFT JOIN FETCH p.classe "
            + "LEFT JOIN FETCH p.atributo LEFT JOIN FETCH p.aptidao ";

    /** Uma consulta para a lista inteira do jogo. */
    @Query(COM_ALVOS + "WHERE p.aptidaoConfig.jogo.id = :jogoId ORDER BY p.grupo, p.id")
    List<AptidaoRequisito> findByJogoId(@Param("jogoId") Long jogoId);

    @Query(COM_ALVOS + "WHERE p.aptidaoConfig.id = :aptidaoId ORDER BY p.grupo, p.id")
    List<AptidaoRequisito> findByAptidaoConfigId(@Param("aptidaoId") Long aptidaoId);
}
