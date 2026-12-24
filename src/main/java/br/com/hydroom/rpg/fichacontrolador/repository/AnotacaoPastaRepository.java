package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.AnotacaoPasta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnotacaoPastaRepository extends JpaRepository<AnotacaoPasta, Long> {

    List<AnotacaoPasta> findByFichaIdAndPastaPaiIsNullOrderByOrdemExibicaoAsc(Long fichaId);

    List<AnotacaoPasta> findByPastaPaiIdOrderByOrdemExibicaoAsc(Long pastaPaiId);

    boolean existsByFichaIdAndPastaPaiIsNullAndNome(Long fichaId, String nome);

    boolean existsByFichaIdAndPastaPaiIdAndNome(Long fichaId, Long pastaPaiId, String nome);

    List<AnotacaoPasta> findByFichaIdOrderByOrdemExibicaoAsc(Long fichaId);

    /** A unique do banco também enxerga a excluída; consulta nativa porque o filtro a esconde. */
    @Query(value = "select * from anotacao_pastas where ficha_id = :fichaId and pasta_pai_id = :paiId "
            + "and nome = :nome and deleted_at is not null", nativeQuery = true)
    Optional<AnotacaoPasta> findExcluida(@Param("fichaId") Long fichaId, @Param("paiId") Long paiId,
                                         @Param("nome") String nome);

    /** Solta o nome preso numa excluída, para outra pasta poder ser renomeada para ele. */
    @Modifying
    @Query(value = "update anotacao_pastas set nome = concat('~', id) where ficha_id = :fichaId "
            + "and pasta_pai_id = :paiId and nome = :nome and deleted_at is not null", nativeQuery = true)
    void liberarNomeDeExcluida(@Param("fichaId") Long fichaId, @Param("paiId") Long paiId,
                               @Param("nome") String nome);
}
