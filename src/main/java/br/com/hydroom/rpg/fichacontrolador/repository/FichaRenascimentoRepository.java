package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaRenascimento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FichaRenascimentoRepository extends JpaRepository<FichaRenascimento, Long> {

    List<FichaRenascimento> findByFichaIdOrderByIdDesc(Long fichaId);

    /** O último que ainda vale. */
    Optional<FichaRenascimento> findFirstByFichaIdAndDesfeitoEmIsNullOrderByIdDesc(Long fichaId);
}
