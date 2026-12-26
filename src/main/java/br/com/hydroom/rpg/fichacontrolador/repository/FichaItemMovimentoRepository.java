package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaItemMovimento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FichaItemMovimentoRepository extends JpaRepository<FichaItemMovimento, Long> {

    List<FichaItemMovimento> findTop100ByFichaIdOrderByIdDesc(Long fichaId);
}
