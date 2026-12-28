package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Uma vez em que o Mestre abriu a mesa online. Nada se apaga, por isso sem {@code BaseEntity}. */
@Entity
@Table(name = "mesas_online", indexes = @Index(name = "idx_mesa_online_jogo", columnList = "jogo_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesaOnline {

    /** Em sequência: nunca sai na resposta. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo", nullable = false, unique = true, length = 36)
    private String codigo;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "aberta_em", nullable = false)
    private LocalDateTime abertaEm;

    /** A abertura ou o último acontecimento que todos viram: o prazo de 12 horas conta daqui. */
    @Column(name = "ultima_visivel_em", nullable = false)
    private LocalDateTime ultimaVisivelEm;

    @Column(name = "encerrada_em")
    private LocalDateTime encerradaEm;

    @Column(name = "rolagem_livre", nullable = false)
    private boolean rolagemLivre;
}
