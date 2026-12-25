package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaTitulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FichaTituloRepository extends JpaRepository<FichaTitulo, Long> {

    List<FichaTitulo> findByFichaIdOrderById(Long fichaId);
}
