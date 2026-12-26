package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoItem;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/**
 * Registro de item passado ou gasto. Os ids são colunas simples, sem FK: a linha do item pode
 * sair da mochila e o registro fica.
 */
@Entity
@Table(name = "ficha_item_movimentos", indexes = {
    @Index(name = "idx_ficha_item_movimento_ficha", columnList = "ficha_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FichaItemMovimento extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoMovimentoItem tipo;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "item_nome", nullable = false, length = 100)
    private String itemNome;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    /** Quem recebeu ou quem passou. Nulo no gasto. */
    @Column(name = "outra_ficha_id")
    private Long outraFichaId;

    /** Só no gasto: a chave do toque. */
    @Column(name = "chave", length = 40)
    private String chave;

    @Column(name = "quem", length = 100)
    private String quem;

    /** O gasto zerou a linha e ela saiu da mochila: o desfazer a traz de volta. */
    @Column(name = "zerou", nullable = false)
    private boolean zerou;

    @Column(name = "desfeito", nullable = false)
    private boolean desfeito;
}
