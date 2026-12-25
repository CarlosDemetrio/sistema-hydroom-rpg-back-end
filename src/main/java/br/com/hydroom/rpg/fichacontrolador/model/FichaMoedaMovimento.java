package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Linha do extrato. Registro técnico: não estende {@link BaseEntity} porque nunca é apagado nem
 * alterado. O par (movimento_id, moeda_id) é o que impede o mesmo pedido de valer duas vezes.
 */
@Entity
@Table(name = "ficha_moeda_movimentos",
        uniqueConstraints = @UniqueConstraint(name = "uk_ficha_moeda_movimento",
                columnNames = {"movimento_id", "moeda_id"}),
        indexes = @Index(name = "idx_ficha_moeda_movimento_ficha", columnList = "ficha_id, criado_em"))
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaMoedaMovimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movimento_id", nullable = false, length = 40)
    private String movimentoId;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Column(name = "moeda_id", nullable = false)
    private Long moedaId;

    @Column(nullable = false)
    private long delta;

    @Column(name = "saldo_depois", nullable = false)
    private long saldoDepois;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimentoMoeda tipo;

    @Column(length = 200)
    private String motivo;

    @Column(nullable = false, length = 100)
    private String autor;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;
}
