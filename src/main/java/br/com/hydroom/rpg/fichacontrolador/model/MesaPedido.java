package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Uma chamada do Mestre: o teste que os chamados vão rolar. */
@Entity
@Table(name = "mesa_pedidos",
        uniqueConstraints = @UniqueConstraint(name = "uk_mesa_pedido_chave",
                columnNames = {"jogo_id", "autor_id", "chave"}),
        indexes = @Index(name = "idx_mesa_pedido_mesa", columnList = "mesa_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesaPedido {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "mesa_id", nullable = false)
    private Long mesaId;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "autor_id", nullable = false)
    private Long autorId;

    /** Gerada no aparelho: o mesmo toque vale uma vez. */
    @Column(name = "chave", nullable = false, length = 40)
    private String chave;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoJogada tipo;

    @Column(name = "config_id")
    private Long configId;

    @Convert(converter = DadosLivresConverter.class)
    @Column(name = "livre", columnDefinition = "TEXT")
    private DadosLivres livre;

    @Column(name = "titulo", nullable = false, length = 100)
    private String titulo;

    @Column(name = "ajuste", nullable = false)
    private int ajuste;

    /** Só o Mestre lê. */
    @Column(name = "dificuldade")
    private Integer dificuldade;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "cancelado_em")
    private LocalDateTime canceladoEm;
}
