package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanheiroModeloConfigRepository extends JpaRepository<CompanheiroModeloConfig, Long> {

    List<CompanheiroModeloConfig> findByJogoIdOrderByOrdemExibicao(Long jogoId);

    @Query("SELECT COUNT(c) > 0 FROM CompanheiroModeloConfig c WHERE c.jogo.id = :jogoId AND LOWER(c.nome) = LOWER(:nome) AND c.deletedAt IS NULL")
    boolean existsByJogoIdAndNomeIgnoreCase(@Param("jogoId") Long jogoId, @Param("nome") String nome);

    @Query("SELECT c FROM CompanheiroModeloConfig c " +
           "LEFT JOIN FETCH c.valoresAtributo " +
           "WHERE c.id = :id AND c.deletedAt IS NULL")
    Optional<CompanheiroModeloConfig> findByIdWithValores(@Param("id") Long id);

    /** Tira o atributo de todos os modelos. Exclusão de fato: a chave única não admite linha excluída. */
    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM companheiro_modelo_atributo WHERE atributo_config_id = :atributoId", nativeQuery = true)
    void removerAtributo(@Param("atributoId") Long atributoId);
}
