package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Efeito com sinal que o Mestre põe num item de um personagem. Não muda o item do catálogo. */
@Entity
@Table(name = "ficha_item_efeitos", indexes = {
    @Index(name = "idx_ficha_item_efeito_item", columnList = "ficha_item_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FichaItemEfeito extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_item_id", nullable = false)
    private FichaItem fichaItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "alvo", nullable = false, length = 12)
    private AlvoEfeito alvo;

    /** Nulo em vida, essência e ameaça. */
    @Column(name = "alvo_config_id")
    private Long alvoConfigId;

    @Column(name = "valor", nullable = false)
    private int valor;

    @Column(name = "nome", nullable = false, length = 80)
    private String nome;
}
