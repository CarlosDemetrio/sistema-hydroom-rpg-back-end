package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaDano;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MesaDanoRepository extends JpaRepository<MesaDano, String> {

    Optional<MesaDano> findByAcaoIdAndJogoId(String acaoId, Long jogoId);

    List<MesaDano> findByJogadaIdInOrderByCriadoEmAscAcaoIdAsc(Collection<String> jogadaIds);

    List<MesaDano> findByMesaIdAndJogadaIdIsNullOrderByCriadoEmDescAcaoIdDesc(Long mesaId, Limit limite);
}
