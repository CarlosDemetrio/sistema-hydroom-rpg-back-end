package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Dinheiro com que o personagem começa, dado pela classe ou pela raça (só um dos dois vem preenchido).
 * Registro técnico: a lista é trocada inteira e apagada de vez, por isso não estende {@link BaseEntity}.
 */
@Entity
@Table(name = "dinheiro_inicial", uniqueConstraints = {
        @UniqueConstraint(name = "uk_dinheiro_classe_moeda", columnNames = {"classe_id", "moeda_id"}),
        @UniqueConstraint(name = "uk_dinheiro_raca_moeda", columnNames = {"raca_id", "moeda_id"})})
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DinheiroInicial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "classe_id")
    private Long classeId;

    @Column(name = "raca_id")
    private Long racaId;

    @Column(name = "moeda_id", nullable = false)
    private Long moedaId;

    @Column(nullable = false)
    private long quantidade;
}
