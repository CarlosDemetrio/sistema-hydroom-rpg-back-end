package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/** Valor inicial de um atributo no modelo e quanto ele cresce a cada nível. */
@Entity
@Table(name = "companheiro_modelo_atributo", uniqueConstraints = {
    @UniqueConstraint(
        name = "uk_companheiro_modelo_atributo",
        columnNames = {"companheiro_modelo_config_id", "atributo_config_id"}
    )
})
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanheiroModeloAtributo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Exclude
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "companheiro_modelo_config_id", nullable = false)
    private CompanheiroModeloConfig companheiroModeloConfig;

    @EqualsAndHashCode.Exclude
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atributo_config_id", nullable = false)
    private AtributoConfig atributoConfig;

    @NotNull
    @Column(name = "valor_base", nullable = false)
    private Integer valorBase;

    @NotNull
    @Column(name = "por_nivel", nullable = false)
    private Integer porNivel;

    /** Igualdade pelo id: carregar a referência quebraria quando ela já foi excluída. */
    @EqualsAndHashCode.Include
    private Long idDaReferencia() {
        return getAtributoConfig() != null ? getAtributoConfig().getId() : null;
    }
}
