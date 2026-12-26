package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Cena do jogo. Quem está nela fica em {@link NpcEmCena}. */
@Entity
@Table(name = "cenas", indexes = @Index(name = "idx_cena_jogo", columnList = "jogo_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class Cena extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "nome", nullable = false, length = 50)
    private String nome;

    @Column(name = "ordem_exibicao", nullable = false)
    private int ordemExibicao;
}
