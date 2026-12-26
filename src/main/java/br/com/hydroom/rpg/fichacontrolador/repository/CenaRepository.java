package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.Cena;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CenaRepository extends JpaRepository<Cena, Long> {

    List<Cena> findByJogoIdOrderByOrdemExibicaoAscIdAsc(Long jogoId);
}
