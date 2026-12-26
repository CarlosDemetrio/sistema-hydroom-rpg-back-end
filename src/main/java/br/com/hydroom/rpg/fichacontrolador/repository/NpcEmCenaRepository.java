package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.NpcEmCena;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NpcEmCenaRepository extends JpaRepository<NpcEmCena, Long> {

    List<NpcEmCena> findByJogoId(Long jogoId);

    @Query("SELECT DISTINCT n.jogoId FROM NpcEmCena n WHERE n.cenaId IS NULL")
    List<Long> findJogosComLinhaSemCena();
}
