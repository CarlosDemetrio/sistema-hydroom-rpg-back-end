package br.com.hydroom.rpg.fichacontrolador.repository;

import jakarta.persistence.LockModeType;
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

    /** Trava a moeda para excluir: espera os lançamentos em curso, e os novos esperam a exclusão. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MoedaConfig m WHERE m.id = :id")
    Optional<MoedaConfig> travarParaExcluir(@Param("id") Long id);

    /** Trava compartilhada: lançamentos não esperam uns aos outros, só a exclusão. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT m FROM MoedaConfig m WHERE m.id = :id")
    Optional<MoedaConfig> travarParaLancar(@Param("id") Long id);
}
