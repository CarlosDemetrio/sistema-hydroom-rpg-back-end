package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MesaPedidoRepository extends JpaRepository<MesaPedido, String> {

    Optional<MesaPedido> findByJogoIdAndAutorIdAndChave(Long jogoId, Long autorId, String chave);

    Optional<MesaPedido> findByIdAndJogoId(String id, Long jogoId);

    Optional<MesaPedido> findByIdAndMesaId(String id, Long mesaId);

    /** As que valem, da mais nova para a mais antiga. */
    List<MesaPedido> findByMesaIdAndCanceladoEmIsNullOrderByCriadoEmDescIdDesc(Long mesaId);

    /** As que ainda esperam alguém. */
    @Query("""
            SELECT p FROM MesaPedido p WHERE p.mesaId = :mesaId AND p.canceladoEm IS NULL
            AND EXISTS (SELECT r.id FROM MesaPedidoResposta r WHERE r.pedidoId = p.id
                        AND r.situacao = br.com.hydroom.rpg.fichacontrolador.model.enums.SituacaoDaChamada.ESPERANDO)""")
    List<MesaPedido> esperando(@Param("mesaId") Long mesaId);
}
