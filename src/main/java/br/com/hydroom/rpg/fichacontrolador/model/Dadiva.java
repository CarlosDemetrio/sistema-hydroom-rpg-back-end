package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import jakarta.persistence.*;
import lombok.*;

/**
 * O que um item empresta a quem o equipa: vantagem, condição ou habilidade (da lista, ou escrita só ali).
 * Todos os campos aceitam nulo; qual vale depende do tipo do efeito.
 */
@Embeddable
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Dadiva {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vantagem_alvo_id")
    private VantagemConfig vantagemAlvo;

    @Column(name = "vantagem_nivel")
    private Integer vantagemNivel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condicao_alvo_id")
    private CondicaoConfig condicaoAlvo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "habilidade_alvo_id")
    private HabilidadeConfig habilidadeAlvo;

    @Column(name = "habilidade_nome", length = 100)
    private String habilidadeNome;

    @Column(name = "habilidade_dano", length = 500)
    private String habilidadeDano;

    @Column(name = "habilidade_descricao", length = 1000)
    private String habilidadeDescricao;

    @Column(name = "habilidade_custo")
    private Integer habilidadeCusto;

    /** Insólitus e vantagem só por item. */
    public boolean soOMestreEntrega() {
        return vantagemAlvo != null && (vantagemAlvo.getTipoVantagem() == TipoVantagem.INSOLITUS
                || Boolean.TRUE.equals(vantagemAlvo.getSoDeItem()));
    }
}
