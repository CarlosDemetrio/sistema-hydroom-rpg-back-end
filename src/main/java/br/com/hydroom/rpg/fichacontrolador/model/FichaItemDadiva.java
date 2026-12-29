package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

/** Vantagem, condição ou habilidade que o Mestre dá a um item de um personagem. Não muda o item do catálogo. */
@Entity
@Table(name = "ficha_item_dadivas", indexes = {
    @Index(name = "idx_ficha_item_dadiva_item", columnList = "ficha_item_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(exclude = {"fichaItem", "dadiva"})
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL and " + AlvoAtivo.VANTAGEM + "vantagem_alvo_id) and "
        + AlvoAtivo.CONDICAO + "condicao_alvo_id) and " + AlvoAtivo.HABILIDADE + "habilidade_alvo_id)")
public class FichaItemDadiva extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_item_id", nullable = false)
    private FichaItem fichaItem;

    /** Só os tipos que emprestam algo. */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_efeito", nullable = false, length = 50)
    private TipoItemEfeito tipoEfeito;

    @EqualsAndHashCode.Exclude
    @Embedded
    private Dadiva dadiva;

    public Dadiva dadivaOuVazia() {
        return dadiva != null ? dadiva : new Dadiva();
    }

    /** A mesma dádiva noutro item. */
    public FichaItemDadiva copiaPara(FichaItem destino) {
        return FichaItemDadiva.builder()
                .fichaItem(destino)
                .tipoEfeito(tipoEfeito)
                .dadiva(dadivaOuVazia().toBuilder().build())
                .build();
    }
}
