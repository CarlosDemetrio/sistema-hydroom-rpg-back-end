package br.com.hydroom.rpg.fichacontrolador.repository.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.ConfiguracaoIa;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracaoIaRepository extends JpaRepository<ConfiguracaoIa, Long> {

    boolean existsByLigadaTrue();
}
