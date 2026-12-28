package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaJogada;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Buscas do jogador e do Mestre separadas de propósito. Com e sem cursor também: o PostgreSQL
 * recusa o parâmetro de data nulo em {@code :em IS NULL OR ...}.
 */
public interface MesaJogadaRepository extends JpaRepository<MesaJogada, String> {

    /** Só o que o jogador pode saber que existe. */
    @Query("""
            SELECT j FROM MesaJogada j WHERE j.mesaId = :mesaId AND j.visivelEm IS NOT NULL
            ORDER BY j.visivelEm DESC, j.id DESC""")
    List<MesaJogada> visiveis(@Param("mesaId") Long mesaId, Limit limite);

    @Query("""
            SELECT j FROM MesaJogada j WHERE j.mesaId = :mesaId AND j.visivelEm IS NOT NULL
            AND (j.visivelEm < :em OR (j.visivelEm = :em AND j.id < :id))
            ORDER BY j.visivelEm DESC, j.id DESC""")
    List<MesaJogada> visiveisAntesDe(@Param("mesaId") Long mesaId, @Param("em") LocalDateTime em,
                                     @Param("id") String id, Limit limite);

    @Query("""
            SELECT j FROM MesaJogada j WHERE j.mesaId = :mesaId
            ORDER BY COALESCE(j.visivelEm, j.criadaEm) DESC, j.id DESC""")
    List<MesaJogada> todas(@Param("mesaId") Long mesaId, Limit limite);

    @Query("""
            SELECT j FROM MesaJogada j WHERE j.mesaId = :mesaId
            AND (COALESCE(j.visivelEm, j.criadaEm) < :em
                 OR (COALESCE(j.visivelEm, j.criadaEm) = :em AND j.id < :id))
            ORDER BY COALESCE(j.visivelEm, j.criadaEm) DESC, j.id DESC""")
    List<MesaJogada> todasAntesDe(@Param("mesaId") Long mesaId, @Param("em") LocalDateTime em,
                                  @Param("id") String id, Limit limite);

    Optional<MesaJogada> findByJogoIdAndAutorIdAndChave(Long jogoId, Long autorId, String chave);

    Optional<MesaJogada> findByIdAndJogoId(String id, Long jogoId);

    /** A única busca por id que serve ao jogador. */
    Optional<MesaJogada> findByIdAndJogoIdAndVisivelEmIsNotNull(String id, Long jogoId);
}
