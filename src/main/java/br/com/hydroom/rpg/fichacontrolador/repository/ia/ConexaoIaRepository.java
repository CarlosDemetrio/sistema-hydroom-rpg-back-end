package br.com.hydroom.rpg.fichacontrolador.repository.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ConexaoIaRepository extends JpaRepository<ConexaoIa, Long> {

    /**
     * Tudo o que uma conexão precisa para valer agora, numa consulta só. O papel da conta entra porque o
     * administrador pode rebaixá-la sem mexer na participação, e no site ela já não alteraria nada.
     */
    String QUE_VALE = """
            SELECT c FROM ConexaoIa c JOIN FETCH c.usuario u JOIN FETCH c.jogo j
            WHERE c.revogadaEm IS NULL AND c.expiraEm > :agora
              AND EXISTS (SELECT g.id FROM ConfiguracaoIa g WHERE g.ligada = true)
              AND u.status = 'ATIVO' AND u.deletedAt IS NULL AND (u.role = 'MESTRE' OR u.tipoUsuario = 'ADMIN')
              AND j.deletedAt IS NULL
              AND EXISTS (SELECT p.id FROM JogoParticipante p WHERE p.jogo = j AND p.usuario = u
                          AND p.role = 'MESTRE' AND p.status = 'APROVADO' AND p.deletedAt IS NULL)
            """;

    @Query(QUE_VALE + " AND c.tipo = 'CHAVE' AND c.segredoResumo = :resumo")
    Optional<ConexaoIa> findQueValePorResumo(@Param("resumo") String resumo, @Param("agora") LocalDateTime agora);

    @Query(QUE_VALE + " AND c.id = :id")
    Optional<ConexaoIa> findQueVale(@Param("id") Long id, @Param("agora") LocalDateTime agora);

    /** As não revogadas, inclusive vencidas. As de jogo excluído somem junto com ele. */
    @Query("""
            SELECT c FROM ConexaoIa c JOIN FETCH c.jogo j
            WHERE c.usuario.id = :usuarioId AND c.revogadaEm IS NULL AND j.deletedAt IS NULL
            ORDER BY c.id DESC
            """)
    List<ConexaoIa> findDoUsuario(@Param("usuarioId") Long usuarioId);

    @Query("""
            SELECT COUNT(c) FROM ConexaoIa c JOIN c.jogo j
            WHERE c.usuario.id = :usuarioId AND c.revogadaEm IS NULL AND c.expiraEm > :agora AND j.deletedAt IS NULL
            """)
    long contarAtivas(@Param("usuarioId") Long usuarioId, @Param("agora") LocalDateTime agora);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ConexaoIa c SET c.revogadaEm = :agora WHERE c.usuario.id = :usuarioId AND c.revogadaEm IS NULL")
    int revogarDoUsuario(@Param("usuarioId") Long usuarioId, @Param("agora") LocalDateTime agora);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE ConexaoIa c SET c.revogadaEm = :agora
            WHERE c.usuario.id = :usuarioId AND c.jogo.id = :jogoId AND c.revogadaEm IS NULL
            """)
    int revogarDoUsuarioNoJogo(@Param("usuarioId") Long usuarioId, @Param("jogoId") Long jogoId,
                               @Param("agora") LocalDateTime agora);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ConexaoIa c SET c.revogadaEm = :agora WHERE c.jogo.id = :jogoId AND c.revogadaEm IS NULL")
    int revogarDoJogo(@Param("jogoId") Long jogoId, @Param("agora") LocalDateTime agora);

    Optional<ConexaoIa> findByAutorizacaoId(String autorizacaoId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ConexaoIa c SET c.revogadaEm = :agora WHERE c.autorizacaoId = :autorizacaoId AND c.revogadaEm IS NULL")
    int revogarDaAutorizacao(@Param("autorizacaoId") String autorizacaoId, @Param("agora") LocalDateTime agora);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ConexaoIa c SET c.expiraEm = :ate WHERE c.id = :id AND c.revogadaEm IS NULL")
    int estender(@Param("id") Long id, @Param("ate") LocalDateTime ate);

    /** Os tokens de toda conexão revogada, seja qual for o caminho da revogação. */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            DELETE FROM oauth2_authorization
            WHERE id IN (SELECT autorizacao_id FROM conexoes_ia WHERE revogada_em IS NOT NULL AND autorizacao_id IS NOT NULL)
            """, nativeQuery = true)
    void apagarAutorizacoesRevogadas();

    /** Só esta coluna: gravar a entidade inteira poderia desfazer uma revogação feita ao mesmo tempo. */
    @Modifying
    @Query("""
            UPDATE ConexaoIa c SET c.ultimoUso = :agora
            WHERE c.id = :id AND (c.ultimoUso IS NULL OR c.ultimoUso < :antesDe)
            """)
    void marcarUso(@Param("id") Long id, @Param("agora") LocalDateTime agora, @Param("antesDe") LocalDateTime antesDe);
}
