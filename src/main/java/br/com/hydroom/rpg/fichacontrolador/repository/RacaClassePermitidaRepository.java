package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.RacaClassePermitida;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository para gerenciar classes permitidas por raça.
 */
@Repository
public interface RacaClassePermitidaRepository extends JpaRepository<RacaClassePermitida, Long> {

    List<RacaClassePermitida> findByRacaId(Long racaId);

    /** Com a classe já carregada; classe excluída fica fora da lista. */
    @Query("SELECT rcp FROM RacaClassePermitida rcp JOIN FETCH rcp.classe WHERE rcp.raca.id = :racaId "
            + "ORDER BY rcp.classe.ordemExibicao, rcp.id")
    List<RacaClassePermitida> findByRacaIdWithClasse(@Param("racaId") Long racaId);

    boolean existsByRacaIdAndClasseId(Long racaId, Long classeId);

    void deleteByRacaId(Long racaId);
}
