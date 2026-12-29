package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * Condição para gastar pontos numa aptidão. Precisa cumprir todos os grupos; em cada grupo, basta
 * uma condição. O alvo do tipo APTIDAO é {@code aptidao}; a dona da condição é {@code aptidaoConfig}.
 */
@Entity
@Table(name = "aptidao_requisitos")
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AptidaoRequisito extends BaseEntity implements Requisito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aptidao_config_id", nullable = false)
    private AptidaoConfig aptidaoConfig;

    @NotNull
    @Column(name = "grupo", nullable = false)
    private Integer grupo;

    @NotNull
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20,
            columnDefinition = "VARCHAR(20) NOT NULL DEFAULT 'VANTAGEM'")
    private TipoPreRequisito tipo = TipoPreRequisito.VANTAGEM;

    /** [VANTAGEM] A vantagem que É EXIGIDA como pré-requisito. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vantagem_requisito_id")
    private VantagemConfig requisito;

    /** [VANTAGEM] Nível mínimo que a vantagem requisito deve estar (padrão: 1). */
    @Min(1)
    @Builder.Default
    @Column(name = "nivel_minimo")
    private Integer nivelMinimo = 1;

    /** [RACA] Raça exigida como pré-requisito. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raca_id")
    private Raca raca;

    /** [CLASSE] Classe exigida como pré-requisito. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classe_id")
    private ClassePersonagem classe;

    /** [ATRIBUTO] Atributo cujo valorBase deve atingir valorMinimo. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atributo_id")
    private AtributoConfig atributo;

    /** [APTIDAO] Aptidão cujo valorBase deve atingir valorMinimo. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aptidao_id")
    private AptidaoConfig aptidao;

    /**
     * [ATRIBUTO / APTIDAO / NIVEL] Valor mínimo numérico exigido.
     * Para NIVEL: nível mínimo do personagem.
     * Para ATRIBUTO: valorBase mínimo do atributo.
     * Para APTIDAO: valorBase mínimo da aptidão.
     */
    @Column(name = "valor_minimo")
    private Integer valorMinimo;

    /** Aptidão não exige bônus. */
    @Override
    public BonusConfig getBonus() {
        return null;
    }
}
