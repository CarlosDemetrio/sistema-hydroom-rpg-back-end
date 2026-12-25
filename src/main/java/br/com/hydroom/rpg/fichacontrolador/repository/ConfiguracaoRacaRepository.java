package br.com.hydroom.rpg.fichacontrolador.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository para gerenciar configurações de raças.
 */
@Repository
public interface ConfiguracaoRacaRepository extends JpaRepository<Raca, Long> {

    /**
     * Busca todas as raças ativas de um jogo, ordenadas por ordem de exibição.
     */
    List<Raca> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    /**
     * Busca raça por nome em um jogo (case-insensitive).
     */
    @Query("SELECT r FROM Raca r WHERE r.jogo.id = :jogoId AND LOWER(r.nome) = LOWER(:nome)")
    Raca findByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    /**
     * Verifica se existe raça com o nome em um jogo (case-insensitive).
     */
    @Query("SELECT COUNT(r) > 0 FROM Raca r WHERE r.jogo.id = :jogoId AND LOWER(r.nome) = LOWER(:nome)")
    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    /**
     * Busca raça por ID com bônus de atributo e classes permitidas via JOIN FETCH.
     */
    @Query("SELECT r FROM Raca r " +
           "LEFT JOIN FETCH r.bonusAtributos " +
           "LEFT JOIN FETCH r.classesPermitidas " +
           "WHERE r.id = :id AND r.deletedAt IS NULL")
    Optional<Raca> findByIdWithRelationships(@Param("id") Long id);

    List<Raca> findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(Long jogoId, String nome);

    /** Trava a linha até o fim da transação. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Raca c WHERE c.id = :id")
    Optional<Raca> travar(@Param("id") Long id);
}
