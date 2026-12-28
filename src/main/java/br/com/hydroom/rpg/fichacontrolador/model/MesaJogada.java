package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VisibilidadeJogada;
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
import java.util.List;

/** Uma jogada da mesa online. O que ela mostra é copiado na hora: mudar a ficha não a muda. */
@Entity
@Table(name = "mesa_jogadas",
        uniqueConstraints = @UniqueConstraint(name = "uk_mesa_jogada_chave",
                columnNames = {"jogo_id", "autor_id", "chave"}),
        indexes = @Index(name = "idx_mesa_jogada_mesa", columnList = "mesa_id, visivel_em"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesaJogada {

    /** UUID feito no servidor: nenhum número em sequência sai para o jogador. */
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

    @Column(name = "ficha_id")
    private Long fichaId;

    @Column(name = "config_id")
    private Long configId;

    @Column(name = "pedido_id", length = 36)
    private String pedidoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoJogada tipo;

    @Column(name = "titulo", nullable = false, length = 100)
    private String titulo;

    @Column(name = "nome_da_ficha")
    private String nomeDaFicha;

    @Column(name = "npc", nullable = false)
    private boolean npc;

    @Column(name = "fisico", nullable = false)
    private boolean fisico;

    @Column(name = "sorte", nullable = false)
    private boolean sorte;

    @Convert(converter = DadosDaJogadaConverter.class)
    @Column(name = "dados", nullable = false, columnDefinition = "TEXT")
    private List<DadoDaJogada> dados;

    @Column(name = "bonus", nullable = false)
    private int bonus;

    @Column(name = "ajuste", nullable = false)
    private int ajuste;

    @Column(name = "total", nullable = false)
    private int total;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibilidade", nullable = false, length = 10)
    private VisibilidadeJogada visibilidade;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    /** Nulo enquanto escondida: é por aqui que a busca do jogador filtra. */
    @Column(name = "visivel_em")
    private LocalDateTime visivelEm;

    @Column(name = "anulada_em")
    private LocalDateTime anuladaEm;

    @Column(name = "motivo", length = 200)
    private String motivo;
}
