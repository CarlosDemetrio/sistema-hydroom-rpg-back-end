package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.GrupoNpc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GrupoNpcRepository extends JpaRepository<GrupoNpc, Long> {

    @Query("select distinct g from GrupoNpc g left join fetch g.fichaIds where g.jogoId = :jogoId")
    List<GrupoNpc> findDoJogo(@Param("jogoId") Long jogoId);
}
