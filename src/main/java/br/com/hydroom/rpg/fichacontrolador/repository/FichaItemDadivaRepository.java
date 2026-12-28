package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaItemDadiva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FichaItemDadivaRepository extends JpaRepository<FichaItemDadiva, Long> {

    /** Só conta item que ainda está numa ficha. */
    @Query("select count(d) > 0 from FichaItemDadiva d join d.fichaItem i where d.dadiva.vantagemAlvo.id = :vantagemId")
    boolean algumItemDaAVantagem(Long vantagemId);
}
