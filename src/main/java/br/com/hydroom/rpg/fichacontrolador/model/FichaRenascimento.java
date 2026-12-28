package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/** Um renascimento ou ascensão feito no aplicativo, com o que é preciso para desfazer. Nunca se apaga. */
@Entity
@Table(name = "ficha_renascimentos", indexes = @Index(name = "idx_ficha_renascimentos_ficha", columnList = "ficha_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FichaRenascimento extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false)
    private Ficha ficha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoRenascimento tipo;

    @Column(nullable = false)
    private int numero;

    @Column(name = "nivel_antes", nullable = false)
    private int nivelAntes;

    /** Só no informado: até que nível iam os ciclos passados. Nulo: o último da tabela. */
    @Column(name = "nivel_dos_ciclos")
    private Integer nivelDosCiclos;

    @Column(name = "xp_antes", nullable = false)
    private long xpAntes;

    @Convert(converter = FotoDoRenascimentoConverter.class)
    @Column(columnDefinition = "TEXT")
    private FotoDoRenascimento foto;

    /** Os guardados de antes, como estavam: nulo se nunca houve. */
    @Column(name = "pontos_atributo_antes")
    private Integer pontosAtributoAntes;

    @Column(name = "pontos_aptidao_antes")
    private Integer pontosAptidaoAntes;

    @Column(name = "pontos_vantagem_antes")
    private Integer pontosVantagemAntes;

    @Column(name = "lancamento_xp_id")
    private Long lancamentoXpId;

    @Column(length = 500)
    private String motivo;

    @Column(name = "autor_nome", nullable = false, length = 100)
    private String autorNome;

    /** Verdadeiro no que o Mestre informou de fora do aplicativo; nulo no que foi feito aqui. */
    @Column(name = "informado")
    private Boolean informado;

    @Column(name = "desfeito_em")
    private LocalDateTime desfeitoEm;

    @Column(name = "desfeito_por_nome", length = 100)
    private String desfeitoPorNome;

    @Column(name = "lancamento_xp_desfeito_id")
    private Long lancamentoXpDesfeitoId;
}
