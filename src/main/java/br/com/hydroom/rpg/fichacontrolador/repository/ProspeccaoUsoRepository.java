package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.ProspeccaoUso;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ProspeccaoUsoStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProspeccaoUsoRepository extends JpaRepository<ProspeccaoUso, Long> {

    @Query("SELECT pu FROM ProspeccaoUso pu WHERE pu.fichaProspeccao.ficha.id = :fichaId AND pu.status = :status")
    List<ProspeccaoUso> findByFichaProspeccaoFichaIdAndStatus(
            @Param("fichaId") Long fichaId,
            @Param("status") ProspeccaoUsoStatus status);

    @Query("SELECT pu FROM ProspeccaoUso pu WHERE pu.fichaProspeccao.ficha.id = :fichaId ORDER BY pu.createdAt DESC")
    List<ProspeccaoUso> findByFichaProspeccaoFichaId(@Param("fichaId") Long fichaId);

    @Query("SELECT pu FROM ProspeccaoUso pu WHERE pu.fichaProspeccao.ficha.jogo.id = :jogoId AND pu.status = :status ORDER BY pu.createdAt DESC")
    List<ProspeccaoUso> findByFichaProspeccaoFichaJogoIdAndStatus(
            @Param("jogoId") Long jogoId,
            @Param("status") ProspeccaoUsoStatus status);

    /** [ficha, dado, usos de dado da sessão não revertidos]. {@code ficha} 0 é o jogo inteiro. */
    @Query("SELECT pu.fichaProspeccao.ficha.id, pu.fichaProspeccao.dadoProspeccaoConfig.id, COUNT(pu) "
            + "FROM ProspeccaoUso pu WHERE pu.fichaProspeccao.ficha.jogo.id = :jogo "
            + "AND (:ficha = 0L OR pu.fichaProspeccao.ficha.id = :ficha) AND pu.sessao >= :corte "
            + "AND pu.status <> br.com.hydroom.rpg.fichacontrolador.model.enums.ProspeccaoUsoStatus.REVERTIDO "
            + "GROUP BY pu.fichaProspeccao.ficha.id, pu.fichaProspeccao.dadoProspeccaoConfig.id")
    List<Object[]> somarDaSessao(@Param("jogo") Long jogoId, @Param("ficha") long fichaId, @Param("corte") long corte);
}
