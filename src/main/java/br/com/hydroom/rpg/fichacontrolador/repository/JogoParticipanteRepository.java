package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository para a entidade JogoParticipante.
 */
@Repository
public interface JogoParticipanteRepository extends JpaRepository<JogoParticipante, Long> {

    @Query("SELECT p FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.deletedAt IS NULL ORDER BY p.createdAt DESC")
    List<JogoParticipante> findByJogoId(@Param("jogoId") Long jogoId);

    List<JogoParticipante> findByUsuarioId(Long usuarioId);

    @Query("SELECT p FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.usuario.id = :usuarioId AND p.deletedAt IS NULL")
    Optional<JogoParticipante> findByJogoIdAndUsuarioId(@Param("jogoId") Long jogoId, @Param("usuarioId") Long usuarioId);

    @Query("SELECT p FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.status = :status AND p.deletedAt IS NULL ORDER BY p.createdAt DESC")
    List<JogoParticipante> findByJogoIdAndStatus(@Param("jogoId") Long jogoId, @Param("status") StatusParticipante status);

    @Query("SELECT COUNT(p) > 0 FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.usuario.id = :usuarioId AND p.deletedAt IS NULL")
    boolean existsByJogoIdAndUsuarioId(@Param("jogoId") Long jogoId, @Param("usuarioId") Long usuarioId);

    @Query("SELECT p FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.role = :role AND p.deletedAt IS NULL")
    List<JogoParticipante> findByJogoIdAndRole(@Param("jogoId") Long jogoId, @Param("role") RoleJogo role);

    @Query("SELECT COUNT(p) > 0 FROM JogoParticipante p WHERE p.usuario.id = :usuarioId AND p.jogo.id = :jogoId AND p.deletedAt IS NULL")
    boolean existsByUsuarioIdAndJogoId(@Param("usuarioId") Long usuarioId, @Param("jogoId") Long jogoId);

    @Query("""
        SELECT p.role FROM JogoParticipante p
        WHERE p.jogo.id = :jogoId
        AND p.usuario.id = :usuarioId
        AND p.deletedAt IS NULL
        AND (p.role <> 'MESTRE' OR p.status = 'APROVADO')
    """)
    List<RoleJogo> findRolesByJogoIdAndUsuarioId(@Param("jogoId") Long jogoId, @Param("usuarioId") Long usuarioId);

    /** Todos os papéis do usuário, de todos os jogos: [jogoId, role]. */
    @Query("SELECT p.jogo.id, p.role FROM JogoParticipante p WHERE p.usuario.id = :usuarioId AND p.deletedAt IS NULL AND (p.role <> 'MESTRE' OR p.status = 'APROVADO')")
    List<Object[]> findJogoIdERoleByUsuarioId(@Param("usuarioId") Long usuarioId);

    @Query("""
        SELECT p FROM JogoParticipante p
        WHERE p.jogo.id = :jogoId
        AND p.role = 'MESTRE'
        AND p.deletedAt IS NULL
    """)
    Optional<JogoParticipante> findMestreByJogoId(@Param("jogoId") Long jogoId);

    /** Quantos jogos essas pessoas alcançam. Só a contagem, para as métricas. */
    @Query("SELECT COUNT(DISTINCT p.jogo.id) FROM JogoParticipante p WHERE p.usuario.email IN :emails "
            + "AND p.status = :status AND p.deletedAt IS NULL AND p.jogo.deletedAt IS NULL")
    long contarJogosDe(@Param("emails") Collection<String> emails, @Param("status") StatusParticipante status);

    @Query("SELECT COUNT(p) FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.deletedAt IS NULL")
    long countByJogoId(@Param("jogoId") Long jogoId);

    @Query("SELECT COUNT(p) > 0 FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.usuario.id = :usuarioId AND p.status = :status AND p.deletedAt IS NULL")
    boolean existsByJogoIdAndUsuarioIdAndStatus(@Param("jogoId") Long jogoId, @Param("usuarioId") Long usuarioId, @Param("status") StatusParticipante status);

    @Query("SELECT COUNT(p) > 0 FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.usuario.id = :usuarioId AND p.role = :role AND p.status = :status AND p.deletedAt IS NULL")
    boolean existsByJogoIdAndUsuarioIdAndRoleAndStatus(@Param("jogoId") Long jogoId, @Param("usuarioId") Long usuarioId, @Param("role") RoleJogo role, @Param("status") StatusParticipante status);

    @Query("SELECT COUNT(p) FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.status = :status AND p.deletedAt IS NULL")
    long countByJogoIdAndStatus(@Param("jogoId") Long jogoId, @Param("status") StatusParticipante status);

    @Query("""
        SELECT p FROM JogoParticipante p
        WHERE p.jogo.id = :jogoId
        AND p.deletedAt IS NULL
        AND (:status IS NULL OR p.status = :status)
        ORDER BY p.createdAt DESC
    """)
    List<JogoParticipante> findByJogoIdAndStatusOpcional(
        @Param("jogoId") Long jogoId,
        @Param("status") StatusParticipante status
    );

    // Participação em jogo excluído não conta: ler o jogo dela falharia
    @Query("SELECT p FROM JogoParticipante p WHERE p.usuario.id = :usuarioId AND p.deletedAt IS NULL AND p.jogo.deletedAt IS NULL")
    List<JogoParticipante> findByUsuarioIdNotDeleted(@Param("usuarioId") Long usuarioId);

    /**
     * Busca participação ativa por jogo, usuário e role (dual-role support — S027-T8).
     * Retorna apenas registros não soft-deleted.
     */
    @Query("SELECT p FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.usuario.id = :usuarioId AND p.role = :role AND p.deletedAt IS NULL")
    Optional<JogoParticipante> findByJogoIdAndUsuarioIdAndRole(
        @Param("jogoId") Long jogoId,
        @Param("usuarioId") Long usuarioId,
        @Param("role") RoleJogo role
    );

    /**
     * Busca participação incluindo registros soft-deleted.
     * Usado para verificar banimentos e re-solicitações (strategy Reactivate).
     * nativeQuery=true necessário para contornar @SQLRestriction da BaseEntity.
     */
    @Query(value = """
        SELECT * FROM jogo_participantes
        WHERE jogo_id = :jogoId AND usuario_id = :usuarioId
        ORDER BY created_at DESC LIMIT 1
    """, nativeQuery = true)
    Optional<JogoParticipante> findByJogoIdAndUsuarioIdIncluindoRemovidos(
        @Param("jogoId") Long jogoId,
        @Param("usuarioId") Long usuarioId
    );

    /** Linha de JOGADOR do usuário, inclusive excluída (a unique (jogo, usuario, role) a mantém ocupada). */
    @Query(value = """
        SELECT * FROM jogo_participantes
        WHERE jogo_id = :jogoId AND usuario_id = :usuarioId AND role = 'JOGADOR'
    """, nativeQuery = true)
    Optional<JogoParticipante> findJogadorIncluindoRemovidos(
        @Param("jogoId") Long jogoId,
        @Param("usuarioId") Long usuarioId
    );

    /** Participações não excluídas do usuário no jogo, pelo e-mail de quem está pedindo. */
    @Query("SELECT p FROM JogoParticipante p WHERE p.jogo.id = :jogoId AND p.usuario.email = :email AND p.deletedAt IS NULL")
    List<JogoParticipante> findDoUsuarioNoJogo(@Param("jogoId") Long jogoId, @Param("email") String email);

    /** Só avança: uma marca mais antiga que a gravada não muda nada. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE JogoParticipante p SET p.muralLidoEm = :ate
        WHERE p.jogo.id = :jogoId AND p.deletedAt IS NULL
        AND p.usuario.id IN (SELECT u.id FROM Usuario u WHERE u.email = :email)
        AND (p.muralLidoEm IS NULL OR p.muralLidoEm < :ate)
    """)
    void avancarMuralLido(@Param("jogoId") Long jogoId, @Param("email") String email, @Param("ate") LocalDateTime ate);

    /** Dos usuários do jogo, os banidos dele ou da aplicação. */
    @Query("""
        SELECT p.usuario.id FROM JogoParticipante p
        WHERE p.jogo.id = :jogoId
        AND p.deletedAt IS NULL
        AND (p.status = br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.BANIDO
             OR p.usuario.status = br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus.BANIDO)
    """)
    Set<Long> idsBanidos(@Param("jogoId") Long jogoId);

    /** Quem pode receber eventos do jogo: [usuarioId, email, role] das participações aprovadas. */
    @Query("""
        SELECT p.usuario.id, p.usuario.email, p.role FROM JogoParticipante p
        WHERE p.jogo.id = :jogoId
        AND p.status = br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.APROVADO
        AND p.deletedAt IS NULL
        AND (p.usuario.status IS NULL OR p.usuario.status <> :banido)
    """)
    List<Object[]> findAprovadosParaEventos(@Param("jogoId") Long jogoId, @Param("banido") UsuarioStatus banido);

    /** Os dois aprovados em algum jogo que ainda existe. */
    @Query("SELECT COUNT(a) > 0 FROM JogoParticipante a, JogoParticipante b "
            + "WHERE a.jogo = b.jogo AND a.jogo.deletedAt IS NULL "
            + "AND a.usuario.id = :umId AND b.usuario.id = :outroId "
            + "AND a.status = br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.APROVADO "
            + "AND b.status = br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.APROVADO "
            + "AND a.deletedAt IS NULL AND b.deletedAt IS NULL")
    boolean temJogoEmComum(@Param("umId") Long umId, @Param("outroId") Long outroId);
}
