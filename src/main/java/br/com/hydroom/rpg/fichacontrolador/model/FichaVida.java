package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;

/**
 * Entidade que armazena os dados de vida de uma ficha.
 */
@Entity
// Só a coluna que mudou vai no UPDATE: um recálculo não regrava vida, essência ou dano que leu antes.
@DynamicUpdate
@Table(name = "ficha_vida", uniqueConstraints = {
    @UniqueConstraint(name = "uk_ficha_vida", columnNames = {"ficha_id"})
})
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaVida extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = ValidationMessages.FichaVida.FICHA_OBRIGATORIA)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false, unique = true)
    private Ficha ficha;

    /**
     * Vigor total (calculado via atributo VIG).
     */
    @NotNull
    @Builder.Default
    @Column(name = "vt", nullable = false)
    private Integer vt = 0;

    /**
     * Bônus de vida proveniente de itens equipados.
     * Zerado e recalculado a cada chamada de FichaCalculationService.recalcular().
     */
    @NotNull
    @Builder.Default
    @Column(name = "itens", nullable = false, columnDefinition = "INTEGER DEFAULT 0")
    private Integer itens = 0;

    @NotNull
    @Builder.Default
    @Column(name = "outros", nullable = false)
    private Integer outros = 0;

    /** Vida inicial do jogo, refeita a cada recálculo, como {@code itens}. Nulo conta 0. */
    @Column(name = "inicial")
    private Integer inicial;

    /**
     * Vida total calculada: vigorTotal + ficha.nivel + vt + ficha.renascimentos + outros.
     * Calculada exclusivamente via FichaCalculationService.calcularVidaTotal().
     * O vigorTotal e o nivel da ficha são externos a esta entidade e não podem ser calculados aqui.
     */
    @NotNull
    @Builder.Default
    @Column(name = "vida_total", nullable = false)
    private Integer vidaTotal = 0;

    /**
     * Vida atual restante do personagem (estado de combate).
     * Inicializada com vidaTotal ao criar a ficha.
     * Atualizada via PUT /fichas/{id}/vida.
     */
    @NotNull
    @Builder.Default
    @Column(name = "vida_atual", nullable = false)
    private Integer vidaAtual = 0;

    /**
     * Quanto a distribuição de pontos somou na vida atual desde que a ficha subiu de nível, para
     * desfazer na mesma medida. Nulo: não houve subida que recuperou.
     */
    @Column(name = "ganho_nivel")
    private Integer ganhoNivel;

    /** O que não deu para tirar ao desfazer (a vida já estava em zero) e não volta a entrar. */
    @Column(name = "devido_nivel")
    private Integer devidoNivel;

    /** Quantas vezes "restaurar tudo" foi aplicado; só cresce. Nulo se nunca. */
    @Column(name = "restauracoes")
    private Integer restauracoes;

    /** Soma dos efeitos temporários (ajuste do Mestre, condição). Zerada e refeita a cada recálculo. */
    @Builder.Default
    @Column(name = "ajuste")
    private Integer ajuste = 0;

    /**
     * Total sem as penalidades temporárias, gravado a cada recálculo: é até onde o atual pode ir.
     * Nulo vale o total.
     */
    @Column(name = "teto")
    private Integer teto;

    public int tetoOuTotal() {
        // Nunca abaixo do total: sem penalidade os dois são o mesmo número
        return Math.max(teto != null ? teto : 0, vidaTotal != null ? vidaTotal : 0);
    }
}
