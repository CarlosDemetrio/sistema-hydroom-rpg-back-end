package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FichaHabilidadeRepository extends JpaRepository<FichaHabilidade, Long> {

    @Query("SELECT h FROM FichaHabilidade h LEFT JOIN FETCH h.habilidadeConfig "
            + "WHERE h.ficha.id = :fichaId ORDER BY h.id")
    List<FichaHabilidade> findByFichaIdComConfig(@Param("fichaId") Long fichaId);

    Optional<FichaHabilidade> findByIdAndFichaId(Long id, Long fichaId);
}
