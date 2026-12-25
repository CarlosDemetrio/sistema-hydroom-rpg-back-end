package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/** Aviso do mural do grupo. {@code conteudo} é o HTML do editor, gravado como veio. */
@Entity
@Table(name = "mural_avisos", indexes = @Index(name = "idx_mural_aviso_jogo", columnList = "jogo_id"))
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Aviso extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String conteudo;

    @Builder.Default
    @Column(nullable = false)
    private boolean fixado = false;

    /** Quando o texto atual foi publicado, em milissegundos: é o que a tela devolve ao marcar como lido. */
    @Column(name = "publicado_em", nullable = false)
    private LocalDateTime publicadoEm;
}
