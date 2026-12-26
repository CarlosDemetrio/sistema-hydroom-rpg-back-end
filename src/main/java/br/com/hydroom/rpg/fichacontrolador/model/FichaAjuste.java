package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaAjuste;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Valor com nome que o Mestre soma ou tira de um número da ficha. */
@Entity
@Table(name = "ficha_ajustes", indexes = @Index(name = "idx_ficha_ajuste_ficha", columnList = "ficha_id"))
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaAjuste extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false)
    private Ficha ficha;

    @Enumerated(EnumType.STRING)
    @Column(name = "alvo", nullable = false, length = 12)
    private AlvoEfeito alvo;

    /** Nulo em vida, essência e ameaça. */
    @Column(name = "alvo_config_id")
    private Long alvoConfigId;

    @Column(name = "valor", nullable = false)
    private Integer valor;

    @Column(name = "nome", nullable = false, length = 80)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", nullable = false, length = 10)
    private CategoriaAjuste categoria;

    /** Ciclo em que a Glória foi ganha. Nulos: Glória antiga ou ajuste que não é Glória. */
    @Column(name = "ciclo_renascimentos")
    private Integer cicloRenascimentos;

    @Column(name = "ciclo_ascensoes")
    private Integer cicloAscensoes;
}
