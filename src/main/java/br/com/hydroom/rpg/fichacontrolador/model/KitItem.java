package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;

/** Uma peça de um kit. Sem exclusão lógica: vive com o kit (orphanRemoval). */
@Entity
@Table(name = "kit_item",
    uniqueConstraints = @UniqueConstraint(name = "uk_kit_item", columnNames = {"kit_id", "item_config_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KitItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kit_id", nullable = false)
    private KitConfig kit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_config_id", nullable = false)
    private ItemConfig itemConfig;

    @Column(nullable = false)
    private int quantidade;

    @Column(nullable = false)
    private int ordem;
}
