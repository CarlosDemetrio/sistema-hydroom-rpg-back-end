package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaMoeda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FichaMoedaRepository extends JpaRepository<FichaMoeda, Long> {

    List<FichaMoeda> findByFichaId(Long fichaId);

    Optional<FichaMoeda> findByFichaIdAndMoedaId(Long fichaId, Long moedaId);

    boolean existsByMoedaId(Long moedaId);
}
