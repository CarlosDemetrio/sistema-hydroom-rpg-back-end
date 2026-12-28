package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import java.util.Collection;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FichaRepository extends JpaRepository<Ficha, Long> {

    List<Ficha> findByJogoId(Long jogoId);

    List<Ficha> findByJogadorId(Long jogadorId);

    List<Ficha> findByJogoIdAndJogadorId(Long jogoId, Long jogadorId);

    /**
     * Conta fichas de jogadores (não NPCs) de um jogo.
     */
    long countByJogoIdAndIsNpcFalseAndDonoFichaIdIsNull(Long jogoId);

    /**
     * Conta fichas de um usuário específico em um jogo (não NPCs).
     */
    long countByJogoIdAndJogadorIdAndIsNpcFalseAndDonoFichaIdIsNull(Long jogoId, Long jogadorId);

    /**
     * Busca fichas com filtros opcionais de classe, raça e nível.
     * Mestre vê todas as fichas de jogadores (isNpc=false).
     */
    @Query("SELECT f FROM Ficha f WHERE f.jogo.id = :jogoId " +
           "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
           "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
           "AND (:nivel IS NULL OR f.nivel = :nivel) " +
           "AND f.isNpc = false " +
           "AND f.donoFichaId IS NULL " +
           "AND f.deletedAt IS NULL " +
           "ORDER BY f.nome")
    List<Ficha> findByJogoIdWithFilters(
            @Param("jogoId") Long jogoId,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca fichas com filtro obrigatório de nome mais filtros opcionais.
     */
    @Query("SELECT f FROM Ficha f WHERE f.jogo.id = :jogoId " +
           "AND LOWER(f.nome) LIKE LOWER(CONCAT('%', :nome, '%')) " +
           "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
           "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
           "AND (:nivel IS NULL OR f.nivel = :nivel) " +
           "AND f.isNpc = false " +
           "AND f.donoFichaId IS NULL " +
           "AND f.deletedAt IS NULL " +
           "ORDER BY f.nome")
    List<Ficha> findByJogoIdWithNomeFilter(
            @Param("jogoId") Long jogoId,
            @Param("nome") String nome,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca fichas de um jogador específico com filtros opcionais de classe, raça e nível.
     */
    @Query("SELECT f FROM Ficha f WHERE f.jogo.id = :jogoId " +
            "AND f.jogadorId = :jogadorId " +
            "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
            "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
            "AND (:nivel IS NULL OR f.nivel = :nivel) " +
            "AND f.isNpc = false " +
            "AND f.donoFichaId IS NULL " +
            "AND f.deletedAt IS NULL " +
            "ORDER BY f.nome")
    List<Ficha> findByJogoIdAndJogadorIdWithFilters(
            @Param("jogoId") Long jogoId,
            @Param("jogadorId") Long jogadorId,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca fichas de um jogador específico com filtro obrigatório de nome mais filtros opcionais.
     */
    @Query("SELECT f FROM Ficha f WHERE f.jogo.id = :jogoId " +
            "AND f.jogadorId = :jogadorId " +
            "AND LOWER(f.nome) LIKE LOWER(CONCAT('%', :nome, '%')) " +
            "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
            "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
            "AND (:nivel IS NULL OR f.nivel = :nivel) " +
            "AND f.isNpc = false " +
            "AND f.donoFichaId IS NULL " +
            "AND f.deletedAt IS NULL " +
            "ORDER BY f.nome")
    List<Ficha> findByJogoIdAndJogadorIdWithNomeFilter(
            @Param("jogoId") Long jogoId,
            @Param("jogadorId") Long jogadorId,
            @Param("nome") String nome,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca top 5 fichas recentemente alteradas de um jogo (não NPCs).
     */
    @Query("SELECT f FROM Ficha f WHERE f.jogo.id = :jogoId AND f.isNpc = false AND f.donoFichaId IS NULL AND f.deletedAt IS NULL ORDER BY f.updatedAt DESC LIMIT 5")
    List<Ficha> findTop5ByJogoIdRecentlyUpdated(@Param("jogoId") Long jogoId);

    /**
     * Conta fichas agrupadas por nível para um jogo (não NPCs).
     */
    @Query("SELECT f.nivel, COUNT(f) FROM Ficha f WHERE f.jogo.id = :jogoId AND f.isNpc = false AND f.donoFichaId IS NULL AND f.deletedAt IS NULL GROUP BY f.nivel")
    List<Object[]> countByJogoIdGroupByNivel(@Param("jogoId") Long jogoId);

    /**
     * Busca fichas de um jogador em um jogo (não NPCs, isNpc=false).
     */
    List<Ficha> findByJogoIdAndJogadorIdAndIsNpcFalseAndDonoFichaIdIsNull(Long jogoId, Long jogadorId);

    /**
     * Busca ficha por ID com JOIN FETCH nos relacionamentos ManyToOne para evitar N+1.
     * Usar quando o FichaMapper.toResponse() precisar acessar raca.nome, classe.nome, etc.
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.id = :id AND f.deletedAt IS NULL")
    Optional<Ficha> findByIdWithRelationships(@Param("id") Long id);

    /**
     * Busca fichas por jogoId com JOIN FETCH nos relacionamentos ManyToOne para evitar N+1.
     * Usar em listagens que retornam FichaResponse (com nomes das relações).
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId " +
           "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
           "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
           "AND (:nivel IS NULL OR f.nivel = :nivel) " +
           "AND f.isNpc = false " +
           "AND f.donoFichaId IS NULL " +
           "AND f.deletedAt IS NULL " +
           "ORDER BY f.nome")
    List<Ficha> findByJogoIdWithFiltersAndRelationships(
            @Param("jogoId") Long jogoId,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca fichas por jogoId com filtro obrigatório de nome e JOIN FETCH nos relacionamentos ManyToOne.
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId " +
           "AND LOWER(f.nome) LIKE LOWER(CONCAT('%', :nome, '%')) " +
           "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
           "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
           "AND (:nivel IS NULL OR f.nivel = :nivel) " +
           "AND f.isNpc = false " +
           "AND f.donoFichaId IS NULL " +
           "AND f.deletedAt IS NULL " +
           "ORDER BY f.nome")
    List<Ficha> findByJogoIdWithNomeFilterAndRelationships(
            @Param("jogoId") Long jogoId,
            @Param("nome") String nome,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca fichas de um jogador com JOIN FETCH nos relacionamentos ManyToOne.
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId " +
           "AND f.jogadorId = :jogadorId " +
           "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
           "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
           "AND (:nivel IS NULL OR f.nivel = :nivel) " +
           "AND f.isNpc = false " +
           "AND f.donoFichaId IS NULL " +
           "AND f.deletedAt IS NULL " +
           "ORDER BY f.nome")
    List<Ficha> findByJogoIdAndJogadorIdWithFiltersAndRelationships(
            @Param("jogoId") Long jogoId,
            @Param("jogadorId") Long jogadorId,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca fichas de um jogador com filtro obrigatório de nome e JOIN FETCH nos relacionamentos ManyToOne.
     */
    @Query("SELECT f FROM Ficha f " +
            "LEFT JOIN FETCH f.jogo " +
            "LEFT JOIN FETCH f.raca " +
            "LEFT JOIN FETCH f.classe " +
            "LEFT JOIN FETCH f.genero " +
            "LEFT JOIN FETCH f.indole " +
            "LEFT JOIN FETCH f.presenca " +
            "WHERE f.jogo.id = :jogoId " +
            "AND f.jogadorId = :jogadorId " +
            "AND LOWER(f.nome) LIKE LOWER(CONCAT('%', :nome, '%')) " +
            "AND (:classeId IS NULL OR f.classe.id = :classeId) " +
            "AND (:racaId IS NULL OR f.raca.id = :racaId) " +
            "AND (:nivel IS NULL OR f.nivel = :nivel) " +
            "AND f.isNpc = false " +
            "AND f.donoFichaId IS NULL " +
            "AND f.deletedAt IS NULL " +
            "ORDER BY f.nome")
    List<Ficha> findByJogoIdAndJogadorIdWithNomeFilterAndRelationships(
            @Param("jogoId") Long jogoId,
            @Param("jogadorId") Long jogadorId,
            @Param("nome") String nome,
            @Param("classeId") Long classeId,
            @Param("racaId") Long racaId,
            @Param("nivel") Integer nivel);

    /**
     * Busca NPCs de um jogo com JOIN FETCH nos relacionamentos ManyToOne.
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId AND f.isNpc = true AND f.donoFichaId IS NULL AND f.deletedAt IS NULL")
    List<Ficha> findByJogoIdAndIsNpcTrueWithRelationships(@Param("jogoId") Long jogoId);

    /**
     * Busca fichas do jogador (não NPCs) com JOIN FETCH nos relacionamentos ManyToOne.
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId AND f.jogadorId = :jogadorId AND f.isNpc = false AND f.donoFichaId IS NULL AND f.deletedAt IS NULL")
    List<Ficha> findByJogoIdAndJogadorIdAndIsNpcFalseWithRelationships(
            @Param("jogoId") Long jogoId,
            @Param("jogadorId") Long jogadorId);

    /**
     * Retorna o jogoId de uma ficha pelo seu ID, sem carregar a entidade completa.
     * Usado pelo AuthorizationService para verificar permissões sem overhead de JOIN FETCH.
     */
    @Query("SELECT f.jogo.id FROM Ficha f WHERE f.id = :id")
    Optional<Long> findJogoIdById(@Param("id") Long id);

    /**
     * Verifica se uma ficha pertence a um jogador específico.
     * Usado pelo AuthorizationService para o bypass de dono da ficha.
     */
    boolean existsByIdAndJogadorId(Long id, Long jogadorId);

    boolean existsByIdAndJogoId(Long id, Long jogoId);

    /**
     * NPCs que o jogador enxerga: os visíveis para todos e os que o Mestre liberou para ele,
     * cada um uma vez (o EXISTS não multiplica linhas).
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId AND f.isNpc = true AND f.deletedAt IS NULL " +
           "AND (f.visivelGlobalmente = true OR EXISTS (SELECT v.id FROM FichaVisibilidade v " +
           "WHERE v.ficha = f AND v.jogadorId = :jogadorId AND v.deletedAt IS NULL)) " +
           "ORDER BY f.nome")
    List<Ficha> findNpcsDoJogador(@Param("jogoId") Long jogoId, @Param("jogadorId") Long jogadorId);
    /**
     * Trava a linha da ficha até o fim da transação. Sem JOIN FETCH: o PostgreSQL recusa
     * {@code FOR UPDATE} com outer join.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Ficha f WHERE f.id = :id")
    Optional<Ficha> findByIdParaAlterar(@Param("id") Long id);

    /** Trava, em ordem de id, as fichas que um recálculo do jogo vai gravar. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Ficha f WHERE f.jogo.id = :jogoId AND f.status NOT IN :paradas ORDER BY f.id")
    List<Ficha> travarDoJogo(@Param("jogoId") Long jogoId, @Param("paradas") Collection<FichaStatus> paradas);

    /**
     * [isNpc, visivelGlobalmente, jogoId] da ficha. Não carrega a entidade: os services que a
     * buscam com trava precisam lê-la do banco, e não do contexto.
     */
    @Query("SELECT f.isNpc, f.visivelGlobalmente, f.jogo.id FROM Ficha f WHERE f.id = :id")
    List<Object[]> findExposicao(@Param("id") Long id);

    /**
     * Companheiros de um jogo. Sem {@code jogadorId}, todos (Mestre); com ele, só os dos
     * personagens desse jogador. Traz mortos e abandonados: a tela filtra.
     */
    @Query("SELECT f FROM Ficha f " +
           "LEFT JOIN FETCH f.jogo " +
           "LEFT JOIN FETCH f.raca " +
           "LEFT JOIN FETCH f.classe " +
           "LEFT JOIN FETCH f.genero " +
           "LEFT JOIN FETCH f.indole " +
           "LEFT JOIN FETCH f.presenca " +
           "WHERE f.jogo.id = :jogoId AND f.donoFichaId IS NOT NULL AND f.deletedAt IS NULL " +
           "AND (:donoId IS NULL OR f.donoFichaId = :donoId) " +
           "AND (:jogadorId IS NULL OR (f.jogadorId = :jogadorId AND f.isNpc = false)) " +
           "ORDER BY f.donoFichaId, f.nome")
    List<Ficha> findCompanheiros(
            @Param("jogoId") Long jogoId,
            @Param("donoId") Long donoId,
            @Param("jogadorId") Long jogadorId);

    /** O dono de um companheiro, sem carregar a ficha; vazio nas demais. */
    @Query("SELECT f.donoFichaId FROM Ficha f WHERE f.id = :id")
    Optional<Long> findDonoFichaId(@Param("id") Long id);

    /** Para o limite de companheiros em jogo. */
    long countByDonoFichaIdAndStatusNotIn(Long donoFichaId, Collection<FichaStatus> status);

    /** Companheiros de uma ficha, travados em ordem de id. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Ficha f WHERE f.donoFichaId = :donoId ORDER BY f.id")
    List<Ficha> travarCompanheiros(@Param("donoId") Long donoId);

    /** Personagem em jogo que renasceu ou ascendeu. NPC e companheiro não contam. */
    @Query("SELECT COUNT(f) > 0 FROM Ficha f WHERE f.jogo.id = :jogoId AND f.isNpc = false "
            + "AND f.donoFichaId IS NULL AND f.status IN ("
            + "br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus.ATIVA, "
            + "br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus.COMPLETA) "
            + "AND (COALESCE(f.renascimentos, 0) > 0 OR COALESCE(f.ascensoes, 0) > 0)")
    boolean existeRenascidoEmJogo(@org.springframework.data.repository.query.Param("jogoId") Long jogoId);

    /** Todas as fichas do jogo que podem estar numa cena: personagens, companheiros e NPCs. */
    @Query("SELECT f.id FROM Ficha f WHERE f.jogo.id = :jogoId AND f.deletedAt IS NULL")
    List<Long> findIdsDoJogo(@Param("jogoId") Long jogoId);

    /**
     * [id, nome, status, vidaAtual, vidaTotal] de todos os NPCs do jogo (o corte de {@code listarNpcs},
     * sem companheiros), numa consulta só.
     */
    @Query("SELECT f.id, f.nome, f.status, v.vidaAtual, v.vidaTotal FROM Ficha f "
            + "LEFT JOIN FichaVida v ON v.ficha = f "
            + "WHERE f.jogo.id = :jogoId AND f.isNpc = true AND f.donoFichaId IS NULL AND f.deletedAt IS NULL "
            + "ORDER BY f.nome, f.id")
    List<Object[]> findNpcsComVida(@Param("jogoId") Long jogoId);

    @Query("SELECT f FROM Ficha f WHERE (f.isNpc = true OR f.donoFichaId IS NOT NULL) "
            + "AND f.semLimiteDePontos IS NULL ORDER BY f.id")
    List<Ficha> findNpcsECompanheirosSemEscolhaDeLimite();
}
