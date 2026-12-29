package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaItemDadiva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FichaItemDadivaRepository extends JpaRepository<FichaItemDadiva, Long> {

    /** Só conta item que ainda está numa ficha que não foi excluída. */
    @Query("select count(d) > 0 from FichaItemDadiva d join d.fichaItem i join i.ficha f "
            + "where d.dadiva.vantagemAlvo.id = :vantagemId and f.deletedAt is null")
    boolean algumItemDaAVantagem(Long vantagemId);
}
