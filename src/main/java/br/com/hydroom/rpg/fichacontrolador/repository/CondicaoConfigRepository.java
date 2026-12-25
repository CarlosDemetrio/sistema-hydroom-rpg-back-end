package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CondicaoConfigRepository extends JpaRepository<CondicaoConfig, Long> {

    List<CondicaoConfig> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    boolean existsByJogoIdAndNomeIgnoreCaseAndIdNot(Long jogoId, String nome, Long id);
}
