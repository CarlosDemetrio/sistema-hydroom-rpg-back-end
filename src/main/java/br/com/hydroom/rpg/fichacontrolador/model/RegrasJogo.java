package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.util.LinkedHashSet;
import java.util.Set;

/** Regras do jogo que o Mestre troca. Sem linha, tudo ligado: ela só nasce na primeira troca. */
@Entity
@Table(name = "regras_jogo")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class RegrasJogo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jogo_id", nullable = false, unique = true)
    private Jogo jogo;

    /** Nomes de ParteDoJogo; nome desconhecido fica guardado e é ignorado. */
    @Convert(converter = ConjuntoDeNomesConverter.class)
    @Column(name = "partes_desligadas", columnDefinition = "TEXT")
    @Builder.Default
    private Set<String> partesDesligadas = new LinkedHashSet<>();

    /** Nulo é verdadeiro. */
    @Column(name = "dano_membro_afeta_vida")
    private Boolean danoMembroAfetaVidaTotal;
}
