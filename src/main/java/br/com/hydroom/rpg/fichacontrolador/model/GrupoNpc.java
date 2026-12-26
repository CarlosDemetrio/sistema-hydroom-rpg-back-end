package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "grupos_npc", indexes = @Index(name = "idx_grupo_npc_jogo", columnList = "jogo_id"))
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class GrupoNpc extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "nome", nullable = false, length = 50)
    private String nome;

    @Column(name = "cor", nullable = false, length = 7)
    private String cor;

    @Column(name = "em_cena", nullable = false)
    private boolean emCena;

    @ElementCollection
    @CollectionTable(name = "grupos_npc_fichas", joinColumns = @JoinColumn(name = "grupo_id"))
    @Column(name = "ficha_id", nullable = false)
    @Builder.Default
    private Set<Long> fichaIds = new HashSet<>();
}
