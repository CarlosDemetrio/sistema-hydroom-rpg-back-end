package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MesaPresencaRepository extends JpaRepository<MesaPresenca, Long> {

    Optional<MesaPresenca> findByMesaIdAndUsuarioId(Long mesaId, Long usuarioId);

    List<MesaPresenca> findByMesaIdAndSaiuEmIsNull(Long mesaId);
}
