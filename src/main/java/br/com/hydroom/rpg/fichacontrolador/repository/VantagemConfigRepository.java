package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.SiglaEmUsoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository para configuração de vantagens.
 */
@Repository
public interface VantagemConfigRepository extends JpaRepository<VantagemConfig, Long> {

    /**
     * Busca todas as vantagens ativas de um jogo, ordenadas.
     */
    List<VantagemConfig> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    /**
     * Verifica se uma vantagem com o nome já existe no jogo.
     */
    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);

    /**
     * Verifica se existe vantagem com a sigla no jogo, excluindo o próprio registro (para updates).
     */
    boolean existsByJogoIdAndSiglaIgnoreCaseAndIdNot(Long jogoId, String sigla, Long id);

    /**
     * Verifica se existe vantagem com a sigla no jogo.
     */
    boolean existsByJogoIdAndSiglaIgnoreCase(Long jogoId, String sigla);

    /**
     * Busca vantagem por ID com pré-requisitos e efeitos carregados (evita N+1 no mapper).
     * Usa duas queries separadas para evitar MultipleBagFetchException com duas coleções.
     */
    @Query("SELECT v FROM VantagemConfig v LEFT JOIN FETCH v.preRequisitos pr WHERE v.id = :id AND v.deletedAt IS NULL")
    Optional<VantagemConfig> findByIdWithPreRequisitos(@Param("id") Long id);

    /**
     * Busca vantagem por ID com efeitos carregados.
     */
    @Query("SELECT v FROM VantagemConfig v LEFT JOIN FETCH v.efeitos e WHERE v.id = :id AND v.deletedAt IS NULL")
    Optional<VantagemConfig> findByIdWithEfeitos(@Param("id") Long id);

    /**
     * Retorna siglas de vantagens com info de entidade para listagem cross-entity.
     */
    @Query("SELECT new br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.SiglaEmUsoResponse(" +
           "'VANTAGEM', v.sigla, v.id, v.nome) " +
           "FROM VantagemConfig v WHERE v.jogo.id = :jogoId AND v.sigla IS NOT NULL AND v.deletedAt IS NULL")
    List<SiglaEmUsoResponse> findSiglasComInfoByJogoId(@Param("jogoId") Long jogoId);

    List<VantagemConfig> findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(Long jogoId, String nome);

    @Query("SELECT v.jogo.id FROM VantagemConfig v WHERE v.id = :id")
    Optional<Long> findJogoIdById(@Param("id") Long id);
}
