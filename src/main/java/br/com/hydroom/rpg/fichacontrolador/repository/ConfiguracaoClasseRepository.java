package br.com.hydroom.rpg.fichacontrolador.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository para gerenciar configurações de classes.
 */
@Repository
public interface ConfiguracaoClasseRepository extends JpaRepository<ClassePersonagem, Long> {

    /**
     * Busca todas as classes ativas de um jogo, ordenadas por ordem de exibição.
     */
    List<ClassePersonagem> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    /**
     * Busca classe por nome em um jogo (case-insensitive).
     */
    @Query("SELECT c FROM ClassePersonagem c WHERE c.jogo.id = :jogoId AND LOWER(c.nome) = LOWER(:nome)")
    ClassePersonagem findByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    /**
     * Verifica se existe classe com o nome em um jogo (case-insensitive).
     */
    @Query("SELECT COUNT(c) > 0 FROM ClassePersonagem c WHERE c.jogo.id = :jogoId AND LOWER(c.nome) = LOWER(:nome)")
    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    /**
     * Busca classe por ID com listas de bônus carregadas (evita N+1 no mapper).
     */
    @Query("SELECT c FROM ClassePersonagem c " +
           "LEFT JOIN FETCH c.bonusConfig " +
           "LEFT JOIN FETCH c.aptidaoBonus " +
           "WHERE c.id = :id AND c.deletedAt IS NULL")
    Optional<ClassePersonagem> findByIdWithBonuses(@Param("id") Long id);

    /**
     * Busca todas as classes ativas de um jogo com coleções de bônus inicializadas,
     * ordenadas por ordem de exibição. Evita LazyInitializationException no mapper.
     *
     * <p>Usa DISTINCT para evitar duplicatas causadas pelo JOIN FETCH duplo.</p>
     */
    @Query("SELECT DISTINCT c FROM ClassePersonagem c " +
           "LEFT JOIN FETCH c.bonusConfig " +
           "LEFT JOIN FETCH c.aptidaoBonus " +
           "WHERE c.jogo.id = :jogoId AND c.deletedAt IS NULL " +
           "ORDER BY c.ordemExibicao")
    List<ClassePersonagem> findByJogoIdWithBonusesOrderByOrdemExibicao(@Param("jogoId") Long jogoId);

    List<ClassePersonagem> findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(Long jogoId, String nome);

    /** Trava a linha até o fim da transação. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ClassePersonagem c WHERE c.id = :id")
    Optional<ClassePersonagem> travar(@Param("id") Long id);

    /** Inclui as excluídas: o nome delas continua ocupado pela chave única. */
    @org.springframework.data.jpa.repository.Query(
            value = "SELECT LOWER(nome) FROM classes_personagem WHERE jogo_id = :jogoId", nativeQuery = true)
    List<String> nomesUsadosNoJogo(@org.springframework.data.repository.query.Param("jogoId") Long jogoId);
}
