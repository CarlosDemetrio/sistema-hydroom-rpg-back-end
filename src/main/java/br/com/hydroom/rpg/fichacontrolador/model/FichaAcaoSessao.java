package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Ação da sessão já aplicada, para que o mesmo toque valha uma única vez.
 *
 * <p>Não estende {@code BaseEntity} de propósito: é registro técnico, apagado de verdade depois
 * de 30 dias. {@code fichaId} é coluna simples, sem FK.</p>
 */
@Entity
@Table(name = "ficha_acoes_sessao", indexes = {
    @Index(name = "idx_ficha_acao_sessao_ficha", columnList = "ficha_id, criado_em")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaAcaoSessao {

    /** Gerado no aparelho. */
    @Id
    @Column(name = "id", length = 40)
    private String id;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    /** Efeito real na vida, com o mesmo sinal do valor pedido. */
    @Column(name = "vida", nullable = false)
    private int vida;

    @Column(name = "essencia", nullable = false)
    private int essencia;

    /**
     * Quanto o mostrado mudou a mais que o gravado. Com penalidade temporária o gravado pode
     * passar do total, e mexer nele corta a diferença; é o que o desfazer devolve. Nulo vale zero.
     */
    @Column(name = "vida_corte")
    private Integer vidaCorte;

    @Column(name = "essencia_corte")
    private Integer essenciaCorte;

    /** Efeito real no membro: negativo é dano, positivo é cura. */
    @Column(name = "membro_valor", nullable = false)
    private int membroValor;

    /** Id da configuração do membro do corpo. */
    @Column(name = "membro_id")
    private Long membroId;

    /** Como o {@code vidaCorte}: quanto o efeito mostrado na parte difere do dano gravado. */
    @Column(name = "membro_corte")
    private Integer membroCorte;

    /** Só no "curar tudo": {@code membroId:dano} de cada parte curada, separados por vírgula. */
    @Column(name = "membros_curados", columnDefinition = "TEXT")
    private String membrosCurados;

    @Column(name = "item_id")
    private Long itemId;

    /** Efeito real na quantidade do item. */
    @Column(name = "item_valor")
    private Integer itemValor;

    @Column(name = "desfeita", nullable = false)
    private boolean desfeita;

    /** Esta ação foi um "restaurar tudo". */
    @Column(name = "restauracao")
    private Boolean restauracao;

    /** A ficha foi restaurada depois desta ação, então ela não se desfaz mais. */
    @Column(name = "restaurada")
    private Boolean restaurada;

    /** Explicação quando a ação entrou só em parte; volta igual na repetição do id. */
    @Column(name = "motivo", length = 200)
    private String motivo;

    /** Contador de restaurações da ficha quando a ação foi aplicada. */
    @Column(name = "restauracao_id")
    private Integer restauracaoId;

    @Builder.Default
    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    /** O que a ação mudou de fato na vida gravada. */
    public int vidaGravada() {
        return vida - (vidaCorte != null ? vidaCorte : 0);
    }

    public int membroGravado() {
        return membroValor - (membroCorte != null ? membroCorte : 0);
    }

    public int essenciaGravada() {
        return essencia - (essenciaCorte != null ? essenciaCorte : 0);
    }
}
