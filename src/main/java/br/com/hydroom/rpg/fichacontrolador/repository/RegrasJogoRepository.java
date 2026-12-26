package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface RegrasJogoRepository extends JpaRepository<RegrasJogo, Long> {

    Optional<RegrasJogo> findByJogoId(Long jogoId);

    /** Dos jogos dados, os que só deixam entrar com a aprovação do Mestre. */
    @Query("SELECT r.jogo.id FROM RegrasJogo r WHERE r.entradaComAprovacao = true AND r.jogo.id IN :jogoIds")
    Set<Long> jogosComAprovacao(@Param("jogoIds") Collection<Long> jogoIds);
}
