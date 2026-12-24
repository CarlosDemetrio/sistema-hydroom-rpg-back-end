package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface FichaAcaoSessaoRepository extends JpaRepository<FichaAcaoSessao, String> {

    @Modifying
    @Query("DELETE FROM FichaAcaoSessao a WHERE a.fichaId = :fichaId AND a.criadoEm < :limite AND a.id NOT IN :preservar")
    void apagarAntigas(@Param("fichaId") Long fichaId, @Param("limite") LocalDateTime limite,
                       @Param("preservar") Collection<String> preservar);

    List<FichaAcaoSessao> findByFichaIdAndRestauradaIsNull(Long fichaId);
}
