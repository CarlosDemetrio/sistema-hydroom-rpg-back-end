package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaProspeccaoGanho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FichaProspeccaoGanhoRepository extends JpaRepository<FichaProspeccaoGanho, Long> {

    Optional<FichaProspeccaoGanho> findByChave(String chave);

    @Query("select g from FichaProspeccaoGanho g join fetch g.dadoProspeccaoConfig "
            + "where g.ficha.id = :ficha and g.sessao >= :desde order by g.id desc")
    List<FichaProspeccaoGanho> daFicha(@Param("ficha") Long fichaId, @Param("desde") long desde);

    /** [ficha, dado, ganhos da sessão atual, ganhos que ainda valem]. {@code ficha} 0 é o jogo inteiro. */
    @Query("select g.ficha.id, g.dadoProspeccaoConfig.id, "
            + "sum(case when g.sessao >= :atual then 1 else 0 end), count(g) "
            + "from FichaProspeccaoGanho g where g.ficha.jogo.id = :jogo and (:ficha = 0L or g.ficha.id = :ficha) "
            + "and coalesce(g.desfeito, false) = false and g.sessao >= :corte "
            + "group by g.ficha.id, g.dadoProspeccaoConfig.id")
    List<Object[]> somar(@Param("jogo") Long jogoId, @Param("ficha") long fichaId,
                         @Param("atual") long atual, @Param("corte") long corte);
}
