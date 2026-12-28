package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository para a entidade Jogo.
 * - deleted_at: soft delete (NULL = ativo)
 * - jogoAtivo: indica qual jogo está selecionado pelo mestre
 */
@Repository
public interface JogoRepository extends JpaRepository<Jogo, Long> {

    /**
     * Busca jogos não deletados onde o usuário é participante.
     */
    @Query("""
        SELECT DISTINCT j FROM Jogo j
        JOIN j.participantes p
        WHERE p.usuario.id = :usuarioId
        AND j.deletedAt IS NULL
        AND p.deletedAt IS NULL
        ORDER BY j.jogoAtivo DESC, j.nome ASC
    """)
    List<Jogo> findByParticipantesUsuarioId(@Param("usuarioId") Long usuarioId);

    /**
     * Busca jogos não deletados em que o usuário não tem participação.
     */
    @Query("""
        SELECT j FROM Jogo j
        WHERE j.deletedAt IS NULL
        AND NOT EXISTS (
            SELECT p.id FROM JogoParticipante p
            WHERE p.jogo = j AND p.usuario.id = :usuarioId AND p.deletedAt IS NULL
        )
        ORDER BY j.nome ASC
    """)
    List<Jogo> findSemParticipacaoDoUsuario(@Param("usuarioId") Long usuarioId);

    /**
     * Busca jogos não deletados onde o usuário é mestre.
     */
    @Query("""
        SELECT DISTINCT j FROM Jogo j
        JOIN j.participantes p
        WHERE p.usuario.id = :usuarioId
        AND p.role = 'MESTRE'
        AND p.status = 'APROVADO'
        AND j.deletedAt IS NULL
        AND p.deletedAt IS NULL
        ORDER BY j.jogoAtivo DESC, j.nome ASC
    """)
    List<Jogo> findByMestreId(@Param("usuarioId") Long usuarioId);

    /**
     * Busca o jogo selecionado (jogoAtivo=true) do mestre.
     * REGRA: Apenas 1 jogo pode ter jogoAtivo=true por mestre.
     */
    @Query("""
        SELECT j FROM Jogo j
        JOIN j.participantes p
        WHERE p.usuario.id = :mestreId
        AND p.role = 'MESTRE'
        AND p.status = 'APROVADO'
        AND j.jogoAtivo = true
        AND j.deletedAt IS NULL
        AND p.deletedAt IS NULL
        ORDER BY j.id DESC
    """)
    List<Jogo> findByMestreIdAndJogoAtivoTrue(@Param("mestreId") Long mestreId);

    /** Segura o jogo até o fim da transação: uma proposta de IA aplicada, ou uma saída de Mestre, por vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM Jogo j WHERE j.id = :jogoId")
    Optional<Jogo> findByIdParaAlterar(@Param("jogoId") Long jogoId);

    /** Soma na linha do banco: duas gravações de regra ao mesmo tempo contam as duas. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Jogo j SET j.versaoRegras = j.versaoRegras + 1 WHERE j.id = :jogoId")
    void somarVersaoRegras(@Param("jogoId") Long jogoId);

    /** Zero quando já tinha: quem chega segundo espera a trava da linha e não entrega de novo. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Jogo j SET j.habilidadesProntasEm = local datetime "
            + "WHERE j.id = :jogoId AND j.habilidadesProntasEm IS NULL")
    int marcarHabilidadesProntas(@Param("jogoId") Long jogoId);


    @Modifying(flushAutomatically = true)
    @Query("UPDATE Jogo j SET j.classesRaciaisProntasEm = local datetime "
            + "WHERE j.id = :jogoId AND j.classesRaciaisProntasEm IS NULL")
    int marcarClassesRaciaisProntas(@Param("jogoId") Long jogoId);

    @Query("SELECT j.id FROM Jogo j WHERE j.classesRaciaisProntasEm IS NULL AND j.deletedAt IS NULL ORDER BY j.id")
    java.util.List<Long> findSemClassesRaciaisProntas();

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Jogo j SET j.classesComunsRetiradasEm = local datetime "
            + "WHERE j.id = :jogoId AND j.classesComunsRetiradasEm IS NULL")
    int marcarClassesComunsRetiradas(@Param("jogoId") Long jogoId);

    @Query("SELECT j.id FROM Jogo j WHERE j.classesComunsRetiradasEm IS NULL AND j.deletedAt IS NULL ORDER BY j.id")
    java.util.List<Long> findSemClassesComunsRetiradas();

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Jogo j SET j.itensPorAtributoEm = local datetime "
            + "WHERE j.id = :jogoId AND j.itensPorAtributoEm IS NULL")
    int marcarItensPorAtributo(@Param("jogoId") Long jogoId);

    @Query("SELECT j.id FROM Jogo j WHERE j.itensPorAtributoEm IS NULL AND j.deletedAt IS NULL ORDER BY j.id")
    java.util.List<Long> findSemItensPorAtributo();

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Jogo j SET j.kitAntigoTrocadoEm = local datetime "
            + "WHERE j.id = :jogoId AND j.kitAntigoTrocadoEm IS NULL")
    int marcarKitAntigoTrocado(@Param("jogoId") Long jogoId);

    @Query("SELECT j.id FROM Jogo j WHERE j.kitAntigoTrocadoEm IS NULL AND j.deletedAt IS NULL ORDER BY j.id")
    java.util.List<Long> findSemKitAntigoTrocado();

    @Query("SELECT j.versaoRegras FROM Jogo j WHERE j.id = :jogoId AND j.deletedAt IS NULL")
    Optional<Long> findVersaoRegras(@Param("jogoId") Long jogoId);
}
