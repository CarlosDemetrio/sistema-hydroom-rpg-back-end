package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** O fim de uma sessão de jogo. O saldo das prospecções é conta feita sobre estas linhas. */
@Entity
@Table(name = "sessoes_encerradas", indexes = @Index(name = "idx_sessao_jogo", columnList = "jogo_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class SessaoEncerrada extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    /** A regra do momento: trocar depois não ressuscita dado. */
    @Column(name = "perdeu", nullable = false)
    private boolean perdeu;

    @Column(name = "desfeita", nullable = false)
    private boolean desfeita;
}
