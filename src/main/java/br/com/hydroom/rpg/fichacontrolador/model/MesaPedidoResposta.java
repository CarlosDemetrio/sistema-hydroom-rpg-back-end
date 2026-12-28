package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.SituacaoDaChamada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uma ficha chamada e o que ela fez com a chamada. */
@Entity
@Table(name = "mesa_pedido_respostas", uniqueConstraints = @UniqueConstraint(name = "uk_mesa_pedido_resposta",
        columnNames = {"pedido_id", "ficha_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesaPedidoResposta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pedido_id", nullable = false, length = 36)
    private String pedidoId;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false, length = 10)
    private SituacaoDaChamada situacao;

    @Column(name = "jogada_id", length = 36)
    private String jogadaId;
}
