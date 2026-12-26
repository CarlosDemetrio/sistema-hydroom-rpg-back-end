package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.Conflito;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ConflitoRepository extends JpaRepository<Conflito, Long> {

    @Query("select c from Conflito c where c.jogoId = :jogoId and c.busca like :padrao escape '\\' "
            + "order by c.createdAt desc, c.id desc")
    Page<Conflito> buscar(@Param("jogoId") Long jogoId, @Param("padrao") String padrao, Pageable pagina);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conflito c where c.id = :id")
    Optional<Conflito> findByIdParaAlterar(@Param("id") Long id);
}
