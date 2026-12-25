package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.SessaoEncerrada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SessaoEncerradaRepository extends JpaRepository<SessaoEncerrada, Long> {

    Optional<SessaoEncerrada> findFirstByJogoIdAndDesfeitaFalseOrderByIdDesc(Long jogoId);

    @Query("select coalesce(max(s.id), 0L) from SessaoEncerrada s "
            + "where s.jogoId = :jogo and s.desfeita = false and s.perdeu = true")
    long corte(@Param("jogo") Long jogoId);
}
