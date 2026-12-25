package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Moeda do jogo. A ordem de exibição é da menor para a maior. */
@Entity
@Table(name = "moedas_config",
        uniqueConstraints = @UniqueConstraint(name = "uk_moeda_jogo_nome", columnNames = {"jogo_id", "nome"}))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class MoedaConfig extends BaseEntity implements ConfiguracaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @Column(nullable = false, length = 50)
    private String nome;

    @Column(nullable = false, length = 7)
    private String cor;

    @Column(nullable = false)
    private int ordemExibicao;

    /** Uma desta vale N da moeda com valor logo abaixo; nulo = sem valor fixo. */
    @Column
    private Long relacao;

    /** Valor na menor moeda, calculado a partir das relações. */
    @Column
    private Long valorBase;

    /** A moeda em que está o preço dos itens do catálogo; no máximo uma por jogo. */
    @Column(nullable = false)
    private boolean precoCatalogo;
}
