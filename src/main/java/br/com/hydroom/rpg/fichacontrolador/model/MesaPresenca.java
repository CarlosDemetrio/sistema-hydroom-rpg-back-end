package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Quem entrou em uma mesa online. Sair só marca {@code saiuEm}. */
@Entity
@Table(name = "mesa_presencas", uniqueConstraints = @UniqueConstraint(name = "uk_mesa_presenca",
        columnNames = {"mesa_id", "usuario_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesaPresenca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mesa_id", nullable = false)
    private Long mesaId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    /** Nulo para o Mestre que entrou sem personagem. */
    @Column(name = "ficha_id")
    private Long fichaId;

    @Column(name = "entrou_em", nullable = false)
    private LocalDateTime entrouEm;

    @Column(name = "saiu_em")
    private LocalDateTime saiuEm;

    @Column(name = "quer_rolar_em")
    private LocalDateTime querRolarEm;
}
