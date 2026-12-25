package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.ClasseVantagemPreDefinida;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ClasseVantagemPreDefinidaRepository extends JpaRepository<ClasseVantagemPreDefinida, Long> {

    List<ClasseVantagemPreDefinida> findByClassePersonagemIdOrderByNivelAscIdAsc(Long classeId);

    List<ClasseVantagemPreDefinida> findByClassePersonagemIdInOrderByNivelAscIdAsc(Collection<Long> classeIds);

    List<ClasseVantagemPreDefinida> findByClassePersonagemIdAndNivel(Long classeId, int nivel);

    @Query("""
        SELECT cvp FROM ClasseVantagemPreDefinida cvp
        JOIN FETCH cvp.vantagemConfig
        WHERE cvp.classePersonagem.id = :classeId
        AND cvp.nivel = :nivel
        AND cvp.deletedAt IS NULL
        """)
    List<ClasseVantagemPreDefinida> findByClasseIdAndNivelWithVantagem(
        @Param("classeId") Long classeId,
        @Param("nivel") int nivel);

    boolean existsByClassePersonagemIdAndNivelAndVantagemConfigId(
        Long classeId, int nivel, Long vantagemConfigId);

    @Query("SELECT p FROM ClasseVantagemPreDefinida p JOIN FETCH p.vantagemConfig "
            + "WHERE p.classePersonagem.id = :id AND p.nivel > :nivel AND p.deletedAt IS NULL ORDER BY p.nivel DESC")
    List<ClasseVantagemPreDefinida> findAcimaDoNivel(@Param("id") Long id, @Param("nivel") int nivel);
}
