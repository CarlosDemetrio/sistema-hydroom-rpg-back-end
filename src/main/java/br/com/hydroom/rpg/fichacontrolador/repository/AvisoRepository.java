package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.Aviso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AvisoRepository extends JpaRepository<Aviso, Long> {

    @Query("""
        SELECT a FROM Aviso a JOIN FETCH a.autor
        WHERE a.jogo.id = :jogoId
        ORDER BY a.fixado DESC, a.publicadoEm DESC, a.id DESC
    """)
    List<Aviso> findDoJogo(@Param("jogoId") Long jogoId);

    Optional<Aviso> findByIdAndJogoId(Long id, Long jogoId);

    long countByJogoId(Long jogoId);

    long countByJogoIdAndPublicadoEmAfter(Long jogoId, LocalDateTime publicadoEm);
}
