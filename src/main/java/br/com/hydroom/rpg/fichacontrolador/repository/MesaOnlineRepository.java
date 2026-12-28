package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MesaOnlineRepository extends JpaRepository<MesaOnline, Long> {

    Optional<MesaOnline> findFirstByJogoIdAndEncerradaEmIsNullOrderByIdDesc(Long jogoId);

    Optional<MesaOnline> findFirstByJogoIdOrderByIdDesc(Long jogoId);

    Optional<MesaOnline> findByJogoIdAndCodigo(Long jogoId, String codigo);

    List<MesaOnline> findByJogoIdOrderByIdDesc(Long jogoId);

    /** Segura a mesa até o fim da transação: quem grava nela entra em fila. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MesaOnline m WHERE m.id = :id")
    Optional<MesaOnline> findByIdParaAlterar(@Param("id") Long id);
}
