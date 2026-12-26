package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/**
 * Uma prospecção ganha com o 20. O nome começa com "Ficha" de propósito: o recálculo do jogo
 * solta da memória pelo nome.
 */
@Entity
@Table(name = "ficha_prospeccao_ganhos",
        indexes = @Index(name = "idx_pros_ganho_ficha", columnList = "ficha_id, sessao"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FichaProspeccaoGanho extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ficha_id", nullable = false)
    private Ficha ficha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dado_prospeccao_config_id", nullable = false)
    private DadoProspeccaoConfig dadoProspeccaoConfig;

    /** Id da última sessão encerrada quando foi ganha; 0 antes da primeira. */
    @Column(name = "sessao", nullable = false)
    private long sessao;

    /** Gerada no aparelho: o mesmo toque não soma duas vezes. */
    @Column(name = "chave", nullable = false, unique = true, length = 40)
    private String chave;

    /** Nulo é falso. */
    @Column(name = "desfeito")
    private Boolean desfeito;
}
