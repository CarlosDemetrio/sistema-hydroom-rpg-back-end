package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaAjuste;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FichaAjusteRepository extends JpaRepository<FichaAjuste, Long> {

    List<FichaAjuste> findByFichaIdOrderById(Long fichaId);
}
