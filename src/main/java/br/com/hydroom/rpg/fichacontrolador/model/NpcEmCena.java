package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Quem está em cena: NPC, personagem ou companheiro, numa cena só. Sair de cena apaga a linha; a ficha
 * não é tocada. Sem {@code cenaId}, o jogo ainda não separou cenas.
 */
@Entity
@Table(name = "npcs_em_cena",
        uniqueConstraints = @UniqueConstraint(name = "uk_npc_em_cena", columnNames = {"jogo_id", "ficha_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NpcEmCena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Column(name = "cena_id")
    private Long cenaId;
}
