package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/**
 * Sub-recurso de Raca: equipamento inicial, fixo ou dentro de um grupo de escolha.
 * Espelho de {@link ClasseEquipamentoInicial}.
 */
@Entity
@Table(name = "raca_equipamentos_iniciais")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class RacaEquipamentoInicial extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raca_id", nullable = false)
    private Raca raca;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_config_id", nullable = false)
    private ItemConfig itemConfig;

    @Column(nullable = false)
    private boolean obrigatorio;

    @Column
    private Integer grupoEscolha;

    @Column(nullable = false)
    @Builder.Default
    private int quantidade = 1;
}
