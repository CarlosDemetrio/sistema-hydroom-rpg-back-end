package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.BadalarConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BadalarConfigRepository extends JpaRepository<BadalarConfig, Long> {

    List<BadalarConfig> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    boolean existsByJogoIdAndNomeIgnoreCaseAndIdNot(Long jogoId, String nome, Long id);
}
