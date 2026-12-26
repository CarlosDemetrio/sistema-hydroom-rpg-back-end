package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** O que um personagem fez numa sessão. O nível é conta feita sobre estas linhas; nenhuma some. */
@Entity
@Table(name = "influencia_lancamentos",
        indexes = @Index(name = "idx_influencia_jogo", columnList = "jogo_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class InfluenciaLancamento extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Convert(converter = AcoesInfluenciaConverter.class)
    @Column(name = "acoes", columnDefinition = "TEXT")
    @Builder.Default
    private List<ConfigInfluencia.Acao> acoes = new ArrayList<>();

    /** Já com os limites de ganho e de perda da sessão. */
    @Column(name = "pontos", nullable = false)
    private int pontos;

    /** As duas regras do momento: trocar depois não refaz o que já foi contado. */
    @Column(name = "pontos_por_nivel", nullable = false)
    private int pontosPorNivel;

    @Column(name = "nivel_inicial", nullable = false)
    private int nivelInicial;

    @Column(name = "participou", nullable = false)
    private boolean participou;

    @Column(name = "desfeito", nullable = false)
    private boolean desfeito;
}
