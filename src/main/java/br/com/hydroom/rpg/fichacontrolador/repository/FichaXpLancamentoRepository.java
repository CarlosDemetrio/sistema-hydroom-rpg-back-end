package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaXpLancamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FichaXpLancamentoRepository extends JpaRepository<FichaXpLancamento, Long> {

    List<FichaXpLancamento> findByFichaIdOrderByIdDesc(Long fichaId);

    Optional<FichaXpLancamento> findByIdAndFichaId(Long id, Long fichaId);

    boolean existsByCorrigeId(Long corrigeId);
}
