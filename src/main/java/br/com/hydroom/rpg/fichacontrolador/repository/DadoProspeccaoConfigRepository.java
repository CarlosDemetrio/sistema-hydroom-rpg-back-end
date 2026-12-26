package br.com.hydroom.rpg.fichacontrolador.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository para configuração de dados de prospecção.
 */
@Repository
public interface DadoProspeccaoConfigRepository extends JpaRepository<DadoProspeccaoConfig, Long> {

    /**
     * Busca todos os dados de prospecção ativos de um jogo, ordenados.
     */
    List<DadoProspeccaoConfig> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    /**
     * Busca dado de prospecção por nome em um jogo.
     */
    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    List<DadoProspeccaoConfig> findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(Long jogoId, String nome);

    /** [id, nome] de todos os dados do jogo, inclusive os apagados: o que já foi gasto guarda o nome. */
    @Query(value = "SELECT id, nome FROM dado_prospeccao_config WHERE jogo_id = :jogoId", nativeQuery = true)
    List<Object[]> nomesComApagados(@Param("jogoId") Long jogoId);
}
