package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.InfluenciaLancamento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InfluenciaLancamentoRepository extends JpaRepository<InfluenciaLancamento, Long> {

    List<InfluenciaLancamento> findByJogoIdOrderByDataAscIdAsc(Long jogoId);
}
