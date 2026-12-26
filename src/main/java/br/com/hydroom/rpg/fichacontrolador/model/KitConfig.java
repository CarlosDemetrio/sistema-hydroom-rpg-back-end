package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

/**
 * Kit de aventureiro do jogo: um pacote de itens que se abre de uma vez. Não é o equipamento inicial de
 * classe e raça ({@link ClasseEquipamentoInicial}).
 */
@Entity
@Table(name = "kit_config",
    uniqueConstraints = @UniqueConstraint(name = "uk_kit_config_jogo_nome", columnNames = {"jogo_id", "nome"}))
@Data
@EqualsAndHashCode(callSuper = true, exclude = "pecas")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
@ToString(exclude = {"jogo", "pecas"})
public class KitConfig extends BaseEntity implements ConfiguracaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(length = 500)
    private String descricao;

    /** Caminho relativo do ícone (autor/nome); nunca uma URL. */
    @Column(length = 80)
    private String icone;

    @Column(nullable = false)
    private int ordemExibicao;

    /** Na edição, nulo mantém as peças gravadas. */
    @OneToMany(mappedBy = "kit", cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("ordem")
    @Builder.Default
    private List<KitItem> pecas = new ArrayList<>();
}
