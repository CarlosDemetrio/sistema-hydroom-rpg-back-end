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

    /**
     * Vantagens do jogo (id, nome, sigla, escondida, excluída, Insólitus) do ponto de vista da pessoa. Escondida:
     * Insólitus que nenhuma ficha dela tem; nenhuma para o ADMIN e o Mestre. SQL direto porque as
     * excluídas entram: ainda há quem as aponte e mostre o nome.
     */
    @Query(value = "SELECT v.id, v.nome, v.sigla, CASE WHEN v.tipo_vantagem = 'INSOLITUS' AND :admin = false "
            + "AND NOT EXISTS (SELECT 1 FROM jogo_participantes p JOIN usuarios u ON u.id = p.usuario_id "
            + "WHERE p.jogo_id = :jogoId AND u.email = :email AND p.role = 'MESTRE' AND p.status = 'APROVADO' "
            + "AND p.deleted_at IS NULL) "
            + "AND NOT EXISTS (SELECT 1 FROM ficha_vantagens fv JOIN fichas f ON f.id = fv.ficha_id "
            + "JOIN usuarios u ON u.id = f.jogador_id WHERE fv.vantagem_config_id = v.id AND u.email = :email "
            + "AND fv.deleted_at IS NULL AND f.deleted_at IS NULL) "
            // Quem tem no inventário um item que a dá também a conhece
            + "AND NOT EXISTS (SELECT 1 FROM ficha_itens fi JOIN fichas f ON f.id = fi.ficha_id "
            + "JOIN usuarios u ON u.id = f.jogador_id JOIN item_efeitos ie ON ie.item_config_id = fi.item_config_id "
            + "WHERE ie.vantagem_alvo_id = v.id AND ie.tipo_efeito = 'DA_VANTAGEM' AND u.email = :email "
            + "AND fi.deleted_at IS NULL AND f.deleted_at IS NULL) "
            + "AND NOT EXISTS (SELECT 1 FROM ficha_itens fi JOIN fichas f ON f.id = fi.ficha_id "
            + "JOIN usuarios u ON u.id = f.jogador_id JOIN ficha_item_dadivas d ON d.ficha_item_id = fi.id "
            + "WHERE d.vantagem_alvo_id = v.id AND d.tipo_efeito = 'DA_VANTAGEM' AND u.email = :email "
            + "AND d.deleted_at IS NULL AND fi.deleted_at IS NULL AND f.deleted_at IS NULL) THEN 1 ELSE 0 END, "
            + "CASE WHEN v.deleted_at IS NULL THEN 0 ELSE 1 END, "
            + "CASE WHEN v.tipo_vantagem = 'INSOLITUS' THEN 1 ELSE 0 END "
            + "FROM vantagem_config v WHERE v.jogo_id = :jogoId", nativeQuery = true)
    List<Object[]> findVisibilidade(@Param("jogoId") Long jogoId, @Param("email") String email,
                                    @Param("admin") boolean admin);
}
