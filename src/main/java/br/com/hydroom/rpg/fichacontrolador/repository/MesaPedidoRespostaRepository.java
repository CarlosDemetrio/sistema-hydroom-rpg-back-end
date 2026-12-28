package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.MesaPedidoResposta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MesaPedidoRespostaRepository extends JpaRepository<MesaPedidoResposta, Long> {

    List<MesaPedidoResposta> findByPedidoIdInOrderById(Collection<String> pedidoIds);

    Optional<MesaPedidoResposta> findByPedidoIdAndFichaId(String pedidoId, Long fichaId);
}
