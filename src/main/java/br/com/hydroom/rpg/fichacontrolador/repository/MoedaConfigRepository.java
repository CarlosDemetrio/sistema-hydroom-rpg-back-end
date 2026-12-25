package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MoedaConfigRepository extends JpaRepository<MoedaConfig, Long> {

    List<MoedaConfig> findByJogoIdOrderByOrdemExibicaoAscIdAsc(Long jogoId);

    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    boolean existsByJogoId(Long jogoId);
}
