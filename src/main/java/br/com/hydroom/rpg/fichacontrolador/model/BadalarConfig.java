package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Fundamento com que o Mestre monta habilidades. Não é habilidade nem classe. */
@Entity
@Table(name = "badalar_config",
        uniqueConstraints = @UniqueConstraint(name = "uk_badalar_config_jogo_nome", columnNames = {"jogo_id", "nome"}))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class BadalarConfig extends BaseEntity implements ConfiguracaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String nome;

    @Size(max = 1000)
    @Column(length = 1000)
    private String descricao;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoBadalar tipo;

    /** Essência para ativar; nulo = não tem. */
    @Column(name = "custo_ativacao")
    private Integer custoAtivacao;

    /** Essência por turno mantido; nulo = não tem. */
    @Column(name = "custo_turno")
    private Integer custoTurno;

    @Size(max = 200)
    @Column(name = "bonus_usados", length = 200)
    private String bonusUsados;

    @Size(max = 500)
    @Column(name = "bonus_concedido", length = 500)
    private String bonusConcedido;

    @Size(max = 500)
    @Column(name = "efeito_escala", length = 500)
    private String efeitoEscala;

    @Size(max = 300)
    @Column(length = 300)
    private String contramedida;

    @Size(max = 1000)
    @Column(length = 1000)
    private String treino;

    @Builder.Default
    @Column(name = "ordem_exibicao", nullable = false)
    private Integer ordemExibicao = 0;
}
