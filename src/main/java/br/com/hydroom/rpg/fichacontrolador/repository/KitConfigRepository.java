package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface KitConfigRepository extends JpaRepository<KitConfig, Long> {

    @Query("""
        SELECT DISTINCT k FROM KitConfig k
        LEFT JOIN FETCH k.pecas p
        WHERE k.jogo.id = :jogoId
        ORDER BY k.ordemExibicao, k.id
        """)
    List<KitConfig> findByJogoIdOrderByOrdemExibicao(@Param("jogoId") Long jogoId);

    /**
     * Deixa os itens dos kits na memória numa consulta só. Juntar o item na consulta dos kits quebraria
     * com item excluído por fora.
     */
    @Query("""
        SELECT DISTINCT i FROM ItemConfig i
        JOIN FETCH i.raridade
        LEFT JOIN FETCH i.efeitos e
        LEFT JOIN FETCH e.dadiva.vantagemAlvo
        WHERE i.id IN (SELECT p.itemConfig.id FROM KitItem p WHERE p.kit.jogo.id = :jogoId)
        """)
    List<ItemConfig> itensDosKits(@Param("jogoId") Long jogoId);

    boolean existsByJogoIdAndNomeIgnoreCase(Long jogoId, String nome);
}
