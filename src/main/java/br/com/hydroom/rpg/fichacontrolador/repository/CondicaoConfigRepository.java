package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CondicaoConfigRepository extends JpaRepository<CondicaoConfig, Long> {

    List<CondicaoConfig> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    boolean existsByJogoIdAndNomeIgnoreCaseAndIdNot(Long jogoId, String nome, Long id);

    /** Sem carregar a condição: quem edita precisa lê-la só depois das travas. */
    @Query("SELECT c.jogo.id FROM CondicaoConfig c WHERE c.id = :id")
    Optional<Long> jogoDaCondicao(@Param("id") Long id);

    /**
     * Para aplicar: trava compartilhada, uma aplicação não espera a outra. Quem também trava fichas
     * trava as fichas antes.
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT c FROM CondicaoConfig c WHERE c.id = :id")
    Optional<CondicaoConfig> travarParaAplicar(@Param("id") Long id);

    /** Para editar ou excluir: espera quem está aplicando. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CondicaoConfig c WHERE c.id = :id")
    Optional<CondicaoConfig> travarParaMudar(@Param("id") Long id);
}
