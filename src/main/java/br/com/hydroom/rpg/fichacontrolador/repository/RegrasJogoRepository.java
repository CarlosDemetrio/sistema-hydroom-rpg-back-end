package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RegrasJogoRepository extends JpaRepository<RegrasJogo, Long> {

    Optional<RegrasJogo> findByJogoId(Long jogoId);
}
