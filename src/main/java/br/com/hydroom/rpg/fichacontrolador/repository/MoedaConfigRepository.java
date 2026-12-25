package br.com.hydroom.rpg.fichacontrolador.repository;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MoedaConfigRepository extends JpaRepository<MoedaConfig, Long> {

    List<MoedaConfig> findByJogoIdOrderByOrdemExibicaoAscIdAsc(Long jogoId);

    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    boolean existsByJogoId(Long jogoId);

    @Query("SELECT m.jogo.id FROM MoedaConfig m WHERE m.id = :id")
    Optional<Long> jogoDaMoeda(@Param("id") Long id);

    /** Toda mudança na configuração começa aqui: trava as moedas do jogo em ordem de id. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MoedaConfig m WHERE m.jogo.id = :jogoId ORDER BY m.id")
    List<MoedaConfig> travarDoJogo(@Param("jogoId") Long jogoId);

    /**
     * Trava compartilhada, sempre em ordem de id: lançamentos não esperam uns aos outros, só quem
     * mexe na configuração, e sem impasse.
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT m FROM MoedaConfig m WHERE m.id IN :ids ORDER BY m.id")
    List<MoedaConfig> travarParaLancar(@Param("ids") Collection<Long> ids);
}
