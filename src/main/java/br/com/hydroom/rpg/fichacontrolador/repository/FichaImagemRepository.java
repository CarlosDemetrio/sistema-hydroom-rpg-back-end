package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaImagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FichaImagemRepository extends JpaRepository<FichaImagem, Long> {
    List<FichaImagem> findByFichaIdOrderByTipoImagemAscOrdemExibicaoAsc(Long fichaId);
    Optional<FichaImagem> findByFichaIdAndTipoImagem(Long fichaId, TipoImagem tipoImagem);
    long countByFichaId(Long fichaId);

    /** [fichaId, imagemId, soDoMestre] do avatar de cada ficha que tem um. */
    @Query("SELECT i.ficha.id, i.id, i.soDoMestre FROM FichaImagem i WHERE i.ficha.id IN :fichaIds "
            + "AND i.tipoImagem = br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem.AVATAR")
    List<Object[]> findAvatares(@Param("fichaIds") Collection<Long> fichaIds);
}
