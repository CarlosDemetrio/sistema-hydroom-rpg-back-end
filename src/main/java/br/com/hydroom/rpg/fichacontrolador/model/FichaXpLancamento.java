package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoLancamentoXp;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Uma mudança de XP. Não se edita nem se apaga: o erro se corrige com um lançamento contrário. */
@Entity
@Table(name = "ficha_xp_lancamentos", indexes = @Index(name = "idx_ficha_xp_lancamentos_ficha", columnList = "ficha_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FichaXpLancamento extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false)
    private Ficha ficha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoLancamentoXp tipo;

    /** Com sinal. */
    @Column(nullable = false)
    private long xp;

    @Column(name = "total_depois", nullable = false)
    private long totalDepois;

    @Column(name = "nivel_antes", nullable = false)
    private int nivelAntes;

    @Column(name = "nivel_depois", nullable = false)
    private int nivelDepois;

    @Column(length = 500)
    private String motivo;

    @Column(name = "corrige_id")
    private Long corrigeId;

    @Column(name = "autor_nome", nullable = false, length = 100)
    private String autorNome;
}
