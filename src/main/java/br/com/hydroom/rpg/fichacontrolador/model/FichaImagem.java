package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

@Entity
// Tabela de nome novo: a antiga "ficha_imagens" tem colunas obrigatórias do Cloudinary que o
// ddl-auto não remove; ela fica parada. Índices também com nome novo, que é único no esquema.
@Table(name = "imagens_da_ficha", indexes = {
    @Index(name = "idx_imagem_da_ficha_ficha", columnList = "ficha_id"),
    @Index(name = "idx_imagem_da_ficha_tipo",  columnList = "tipo_imagem")
})
@SQLRestriction("deleted_at IS NULL")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FichaImagem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ficha_id", nullable = false)
    private Ficha ficha;

    /** Chave do arquivo no armazenamento; não sai nas respostas */
    @Column(nullable = false, length = 512)
    private String chave;

    @Column(name = "chave_miniatura", length = 512)
    private String chaveMiniatura;

    @Column(length = 200)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_imagem", nullable = false, length = 20)
    private TipoImagem tipoImagem;

    @Column(name = "ordem_exibicao", nullable = false)
    @Builder.Default
    private Integer ordemExibicao = 0;

    /** Só em NPC: a imagem que o jogador não vê. Nulo: ele vê. */
    @Column(name = "so_do_mestre")
    private Boolean soDoMestre;
}
