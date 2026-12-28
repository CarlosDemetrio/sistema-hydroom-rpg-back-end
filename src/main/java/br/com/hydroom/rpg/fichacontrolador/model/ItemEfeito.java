package br.com.hydroom.rpg.fichacontrolador.model;

import org.hibernate.annotations.SQLRestriction;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import jakarta.persistence.*;
import lombok.*;

/**
 * Efeito concreto de um item de configuração.
 *
 * <p>Define o que o item faz ao ser equipado pelo personagem: bônus a atributo,
 * aptidão, derivado, vida, essência, fórmula customizada ou modificação de dado.</p>
 *
 * <p>Sem soft delete — gerenciado pelo lifecycle do ItemConfig (orphanRemoval).</p>
 */
@Entity
@SQLRestriction(AlvoAtivo.ATRIBUTO + "atributo_alvo_id) and " + AlvoAtivo.APTIDAO + "aptidao_alvo_id) and "
        + AlvoAtivo.BONUS + "bonus_alvo_id) and " + AlvoAtivo.VANTAGEM + "vantagem_alvo_id) and "
        + AlvoAtivo.CONDICAO + "condicao_alvo_id) and " + AlvoAtivo.HABILIDADE + "habilidade_alvo_id)")
@Table(name = "item_efeitos")
@Data
@EqualsAndHashCode(callSuper = false, exclude = "dadiva")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"itemConfig", "dadiva"})
public class ItemEfeito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_config_id", nullable = false)
    private ItemConfig itemConfig;

    @Column(nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private TipoItemEfeito tipoEfeito;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atributo_alvo_id")
    private AtributoConfig atributoAlvo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aptidao_alvo_id")
    private AptidaoConfig aptidaoAlvo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bonus_alvo_id")
    private BonusConfig bonusAlvo;

    @Column
    private Integer valorFixo;

    @Column(length = 200)
    private String formula;

    @Column(length = 300)
    private String descricaoEfeito;

    /** Onde a fórmula soma quando o alvo não é uma configuração: só VIDA ou ESSENCIA. */
    @Enumerated(EnumType.STRING)
    @Column(name = "alvo_formula", length = 10)
    private AlvoEfeito alvoFormula;

    @Column(name = "dado_nome", length = 60)
    private String dadoNome;

    @Column(name = "dado_faces")
    private Integer dadoFaces;

    @Column(name = "dado_quantidade")
    private Integer dadoQuantidade;

    /** Só nos tipos que emprestam algo. O Hibernate devolve nulo quando tudo está vazio. */
    @Embedded
    private Dadiva dadiva;

    public Dadiva dadivaOuVazia() {
        return dadiva != null ? dadiva : new Dadiva();
    }
}
