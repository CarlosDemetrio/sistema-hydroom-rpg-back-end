package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;

/** Os lances em JSON, à parte para a lista nunca os carregar. */
@Entity
@Table(name = "conflitos_relatos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConflitoRelato {

    @Id
    @Column(name = "conflito_id")
    private Long conflitoId;

    @Column(name = "lances", nullable = false, columnDefinition = "TEXT")
    private String lances;
}
