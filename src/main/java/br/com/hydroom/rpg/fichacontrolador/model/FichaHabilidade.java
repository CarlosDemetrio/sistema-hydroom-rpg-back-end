package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

/**
 * Habilidade de um personagem. A da lista do jogo é referência, não cópia: nome, dano, descrição e
 * custo vêm do cadastro. A própria guarda os quatro aqui.
 */
@Entity
@Table(name = "ficha_habilidades", indexes = @Index(name = "idx_ficha_habilidades_ficha", columnList = "ficha_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FichaHabilidade extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false)
    private Ficha ficha;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "habilidade_config_id")
    private HabilidadeConfig habilidadeConfig;

    @Size(max = 100)
    @Column(length = 100)
    private String nome;

    @Size(max = 500)
    @Column(name = "dano_efeito", length = 500)
    private String danoEfeito;

    @Size(max = 1000)
    @Column(length = 1000)
    private String descricao;

    @Column(name = "custo_essencia")
    private Integer custoEssencia;

    /** Nomes das habilidades que esta linha já foi, do mais antigo ao mais novo. */
    @Builder.Default
    @Convert(converter = ListaTextoConverter.class)
    @Column(name = "anteriores", columnDefinition = "TEXT")
    private List<String> anteriores = new ArrayList<>();

    /** Itens equipados que dão esta habilidade. Preenchido só na leitura. */
    @Transient
    @Builder.Default
    @EqualsAndHashCode.Exclude
    private List<String> pelosItens = List.of();

    public boolean daPropriaFicha() {
        return habilidadeConfig == null;
    }

    /** Falso só quando a habilidade tem classes e a da ficha não está entre elas. */
    public boolean daClasse() {
        return daPropriaFicha() || habilidadeConfig.serveA(ficha.getClasse());
    }

    public String nomeVigente() {
        return daPropriaFicha() ? nome : habilidadeConfig.getNome();
    }

    public String danoVigente() {
        return daPropriaFicha() ? danoEfeito : habilidadeConfig.getDanoEfeito();
    }

    public String descricaoVigente() {
        return daPropriaFicha() ? descricao : habilidadeConfig.getDescricao();
    }

    public Integer custoVigente() {
        return daPropriaFicha() ? custoEssencia : habilidadeConfig.getCustoEssencia();
    }
}
