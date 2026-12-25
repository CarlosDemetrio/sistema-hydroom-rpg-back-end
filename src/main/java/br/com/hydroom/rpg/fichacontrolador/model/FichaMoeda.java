package br.com.hydroom.rpg.fichacontrolador.model;

import org.hibernate.annotations.ColumnDefault;
import jakarta.persistence.*;
import lombok.*;

/**
 * Quanto a ficha tem de uma moeda. Registro técnico: não estende {@link BaseEntity} porque nunca é
 * apagado (saldo zero fica zero) e o histórico está em {@link FichaMoedaMovimento}.
 */
@Entity
@Table(name = "ficha_moedas",
        uniqueConstraints = @UniqueConstraint(name = "uk_ficha_moeda", columnNames = {"ficha_id", "moeda_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaMoeda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Column(name = "moeda_id", nullable = false)
    private Long moedaId;

    @Column(nullable = false)
    private long quantidade;

    /** Quanto do saldo ainda é dinheiro inicial: só isso a troca de classe ou de raça pode tirar. */
    @Column(name = "inicial_restante", nullable = false)
    @ColumnDefault("0")
    private long inicialRestante;
}
