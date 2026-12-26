package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;
import java.util.ArrayList;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/**
 * Configuração de habilidade do jogo.
 *
 * <p>Habilidades são ações especiais que personagens podem executar em combate ou fora dele.
 * A diferença desta entidade em relação às demais configurações é que JOGADOR
 * também pode criar, editar e deletar — não apenas MESTRE.</p>
 */
@Entity
@Table(
    name = "habilidade_config",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_habilidade_config_jogo_nome",
        columnNames = {"jogo_id", "nome"}
    )
)
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class HabilidadeConfig extends BaseEntity implements ConfiguracaoEntity {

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

    @Size(max = 500)
    @Column(name = "dano_efeito", length = 500)
    private String danoEfeito;

    /** Essência gasta ao usar; nulo = não gasta. */
    @Min(0)
    @Max(999)
    @Column(name = "custo_essencia")
    private Integer custoEssencia;

    @NotNull
    @Min(0)
    @Builder.Default
    @Column(name = "ordem_exibicao", nullable = false)
    private Integer ordemExibicao = 0;

    /** Nomes dos Badalares usados na montagem: cópia, para o cadastro apagado não mudar nada. */
    @Builder.Default
    @Convert(converter = ListaTextoConverter.class)
    @Column(name = "badalares", columnDefinition = "TEXT")
    private List<String> badalares = new ArrayList<>();

    @Builder.Default
    @Convert(converter = ListaTextoConverter.class)
    @Column(name = "tags", columnDefinition = "TEXT")
    private List<String> tags = new ArrayList<>();

    /** Vazio: qualquer classe. Classe excluída continua aqui: a habilidade não vira de todos. */
    @Builder.Default
    @Convert(converter = ListaDeIdsConverter.class)
    @Column(name = "classe_ids", columnDefinition = "TEXT")
    private List<Long> classeIds = new ArrayList<>();

    /** Nulo: fora da progressão. */
    @Min(1)
    @Max(100)
    @Column(name = "nivel_minimo")
    private Integer nivelMinimo;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evolui_de_id")
    private HabilidadeConfig evoluiDe;

    /** Sem classe, serve a todas. */
    public boolean serveA(ClassePersonagem classe) {
        return classeIds.isEmpty() || classe != null && classeIds.contains(classe.getId());
    }
}
