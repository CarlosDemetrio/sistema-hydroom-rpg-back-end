package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.SQLRestriction;

/** Condição que está valendo numa ficha. */
@Entity
@Table(name = "ficha_condicoes", indexes = @Index(name = "idx_ficha_condicao_ficha", columnList = "ficha_id"))
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaCondicao extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Ficha ficha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condicao_config_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private CondicaoConfig condicao;

    @Enumerated(EnumType.STRING)
    @Column(name = "duracao_tipo", nullable = false, length = 16)
    private DuracaoCondicao duracaoTipo;

    /** Só em {@link DuracaoCondicao#RODADAS}. */
    @Column(name = "rodadas_restantes")
    private Integer rodadasRestantes;

    @Column(name = "acumulos", nullable = false)
    private Integer acumulos;

    @Column(name = "aplicada_por", length = 100)
    private String aplicadaPor;
}
