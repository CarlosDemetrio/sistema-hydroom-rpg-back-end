package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Modelo de companheiro: o nome vira o tipo, com os atributos e quanto cada um cresce por nível. */
@Entity
@Table(name = "companheiro_modelo_config", uniqueConstraints = {
    @UniqueConstraint(name = "uk_companheiro_modelo_config_jogo_nome", columnNames = {"jogo_id", "nome"})
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = "valoresAtributo")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanheiroModeloConfig extends BaseEntity implements ConfiguracaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @NotBlank
    @Size(max = 40)
    @Column(nullable = false, length = 40)
    private String nome;

    @Size(max = 500)
    @Column(length = 500)
    private String descricao;

    @Builder.Default
    @Column(name = "ordem_exibicao", nullable = false)
    private Integer ordemExibicao = 0;

    @OneToMany(mappedBy = "companheiroModeloConfig", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @Builder.Default
    private List<CompanheiroModeloAtributo> valoresAtributo = new ArrayList<>();
}
