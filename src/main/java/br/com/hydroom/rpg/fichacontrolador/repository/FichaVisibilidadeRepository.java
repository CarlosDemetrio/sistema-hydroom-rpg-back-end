package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaVisibilidade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface FichaVisibilidadeRepository extends JpaRepository<FichaVisibilidade, Long> {

    List<FichaVisibilidade> findByFichaId(Long fichaId);

    Optional<FichaVisibilidade> findByFichaIdAndJogadorId(Long fichaId, Long jogadorId);

    boolean existsByFichaIdAndJogadorId(Long fichaId, Long jogadorId);

    /**
     * Busca o par (ficha, jogador) mesmo quando excluído: a query nativa ignora o @SQLRestriction,
     * e a unique do banco também vale para a linha excluída.
     */
    @Query(value = "SELECT * FROM ficha_visibilidades WHERE ficha_id = :fichaId AND jogador_id = :jogadorId",
            nativeQuery = true)
    Optional<FichaVisibilidade> findIncluindoExcluidas(@Param("fichaId") Long fichaId,
                                                       @Param("jogadorId") Long jogadorId);

    /**
     * Busca IDs dos jogadores com acesso aos stats de um NPC específico.
     */
    @Query("SELECT fv.jogadorId FROM FichaVisibilidade fv WHERE fv.ficha.id = :fichaId AND fv.deletedAt IS NULL")
    List<Long> findJogadorIdsByFichaId(@Param("fichaId") Long fichaId);

    /** Das fichas pedidas, as que têm os números liberados para o jogador. */
    @Query("SELECT fv.ficha.id FROM FichaVisibilidade fv WHERE fv.jogadorId = :jogadorId "
            + "AND fv.ficha.id IN :fichaIds AND fv.deletedAt IS NULL")
    Set<Long> findFichaIdsLiberadas(@Param("jogadorId") Long jogadorId,
                                    @Param("fichaIds") Collection<Long> fichaIds);
}
