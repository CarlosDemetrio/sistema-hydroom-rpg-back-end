package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/** O {@code join fetch} deixa de fora a condição cuja configuração foi excluída. */
public interface FichaCondicaoRepository extends JpaRepository<FichaCondicao, Long> {

    @Query("select fc from FichaCondicao fc join fetch fc.condicao c where fc.ficha.id = :fichaId order by fc.id")
    List<FichaCondicao> daFicha(@Param("fichaId") Long fichaId);

    @Query("""
            select fc from FichaCondicao fc join fetch fc.condicao c join fetch fc.ficha f
             where f.jogo.id = :jogoId and f.status in (:status) order by f.id, fc.id""")
    List<FichaCondicao> doJogo(@Param("jogoId") Long jogoId, @Param("status") Collection<FichaStatus> status);
}
