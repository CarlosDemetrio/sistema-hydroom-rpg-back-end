package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EstadoConflito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VencedorConflito;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;
import java.util.List;

/** O resultado de uma luta. A data é {@code createdAt}; o relato fica em {@link ConflitoRelato}. */
@Entity
@Table(name = "conflitos", indexes = @Index(name = "idx_conflito_jogo", columnList = "jogo_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class Conflito extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "nome_a", nullable = false, length = 60)
    private String nomeA;

    @Column(name = "nome_b", nullable = false, length = 60)
    private String nomeB;

    @Enumerated(EnumType.STRING)
    @Column(name = "vencedor", nullable = false, length = 10)
    private VencedorConflito vencedor;

    @Column(name = "rodadas", nullable = false)
    private int rodadas;

    @Column(name = "pelo_limite", nullable = false)
    private boolean peloLimite;

    @Convert(converter = ParticipantesConflitoConverter.class)
    @Column(name = "participantes", nullable = false, columnDefinition = "TEXT")
    private List<ParticipanteConflito> participantes;

    /** Nomes dos lados e dos NPCs, sem acento e em minúsculas. */
    @Column(name = "busca", nullable = false, columnDefinition = "TEXT")
    private String busca;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoConflito estado;

    @Column(name = "aplicado_por")
    private String aplicadoPor;

    @Column(name = "aplicado_em")
    private LocalDateTime aplicadoEm;

    @Column(name = "desfeito_em")
    private LocalDateTime desfeitoEm;
}
