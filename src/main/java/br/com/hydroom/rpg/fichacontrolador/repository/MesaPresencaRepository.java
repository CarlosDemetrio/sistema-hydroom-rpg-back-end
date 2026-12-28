package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MesaPresencaRepository extends JpaRepository<MesaPresenca, Long> {

    Optional<MesaPresenca> findByMesaIdAndUsuarioId(Long mesaId, Long usuarioId);

    List<MesaPresenca> findByMesaIdAndSaiuEmIsNull(Long mesaId);

    /** O personagem está com alguém numa mesa não encerrada, com acontecimento depois do {@code limite}. */
    @Query("""
            SELECT COUNT(p) > 0 FROM MesaPresenca p, MesaOnline m
            WHERE m.id = p.mesaId AND m.jogoId = :jogoId AND p.fichaId = :fichaId AND p.saiuEm IS NULL
                AND m.encerradaEm IS NULL AND m.ultimaVisivelEm > :limite
            """)
    boolean fichaNaMesaAberta(@Param("jogoId") Long jogoId, @Param("fichaId") Long fichaId,
                              @Param("limite") LocalDateTime limite);
}
