package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

/** Condição que o Mestre configura e aplica em fichas: envenenado, caído, abençoado. */
@Entity
@Table(name = "condicoes_config",
        uniqueConstraints = @UniqueConstraint(name = "uk_condicao_jogo_nome", columnNames = {"jogo_id", "nome"}))
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CondicaoConfig extends BaseEntity implements ConfiguracaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Jogo jogo;

    @Column(name = "nome", nullable = false, length = 50)
    private String nome;

    @Column(name = "descricao", length = 500)
    private String descricao;

    @Column(name = "cor", nullable = false, length = 7)
    private String cor;

    @Enumerated(EnumType.STRING)
    @Column(name = "duracao_tipo", nullable = false, length = 16)
    private DuracaoCondicao duracaoTipo;

    /** Só em {@link DuracaoCondicao#RODADAS}. */
    @Column(name = "duracao_rodadas")
    private Integer duracaoRodadas;

    @Builder.Default
    @Column(name = "acumula", nullable = false)
    private Boolean acumula = false;

    @Builder.Default
    @Column(name = "jogador_pode_aplicar", nullable = false)
    private Boolean jogadorPodeAplicar = false;

    @Column(name = "dano_por_rodada")
    private Integer danoPorRodada;

    @Builder.Default
    @Column(name = "ordem_exibicao", nullable = false)
    private Integer ordemExibicao = 0;

    @Builder.Default
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "condicao_efeitos", joinColumns = @JoinColumn(name = "condicao_config_id"))
    @OrderColumn(name = "ordem")
    private List<EfeitoAlvo> efeitos = new ArrayList<>();
}
