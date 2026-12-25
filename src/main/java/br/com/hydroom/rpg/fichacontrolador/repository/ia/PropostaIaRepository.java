package br.com.hydroom.rpg.fichacontrolador.repository.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PropostaIaRepository extends JpaRepository<PropostaIa, Long> {

    @EntityGraph(attributePaths = {"jogo", "usuario", "aplicadaPor"})
    @Query("SELECT p FROM PropostaIa p WHERE p.id = :id")
    Optional<PropostaIa> findCompleta(@Param("id") Long id);

    @EntityGraph(attributePaths = {"jogo", "usuario", "aplicadaPor"})
    Page<PropostaIa> findByJogoIdOrderByIdDesc(Long jogoId, Pageable pagina);

    Optional<PropostaIa> findFirstByJogoIdAndStatusOrderByAplicadaEmDescIdDesc(Long jogoId, StatusPropostaIa status);

    /** Espera quem estiver aplicando ou recusando a mesma proposta. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PropostaIa p WHERE p.id = :id")
    Optional<PropostaIa> findByIdParaAlterar(@Param("id") Long id);
}
