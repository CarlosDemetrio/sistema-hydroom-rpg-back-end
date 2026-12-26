package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaRenascimento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FichaRenascimentoRepository extends JpaRepository<FichaRenascimento, Long> {

    List<FichaRenascimento> findByFichaIdOrderByIdDesc(Long fichaId);

    /** O último feito no aplicativo que ainda vale. */
    Optional<FichaRenascimento> findFirstByFichaIdAndInformadoIsNullAndDesfeitoEmIsNullOrderByIdDesc(Long fichaId);

    /** Os ciclos passados que o Mestre informou, se ainda valem. */
    Optional<FichaRenascimento> findFirstByFichaIdAndInformadoIsTrueAndDesfeitoEmIsNullOrderByIdDesc(Long fichaId);
}
