package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.DinheiroInicial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DinheiroInicialRepository extends JpaRepository<DinheiroInicial, Long> {

    List<DinheiroInicial> findByClasseId(Long classeId);

    List<DinheiroInicial> findByRacaId(Long racaId);

    boolean existsByMoedaId(Long moedaId);
}
