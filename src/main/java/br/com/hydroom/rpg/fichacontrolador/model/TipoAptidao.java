package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Tipo de aptidão (Física, Mental, etc.).
 */
@Entity
@Table(name = "tipo_aptidao", indexes = {
    @Index(name = "idx_tipo_aptidao_jogo", columnList = "jogo_id")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_tipo_aptidao_jogo_nome", columnNames = {"jogo_id", "nome"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TipoAptidao extends BaseEntity implements ConfiguracaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, length = 50)
    private String nome;

    @Size(max = 500)
    @Column(length = 500)
    private String descricao;

    @Builder.Default
    @Column(name = "ordem_exibicao")
    private Integer ordemExibicao = 0;

    /** "FISICA" é "Física": o nome do tipo casa sem olhar acento nem maiúsculas. */
    public static boolean mesmoNome(String um, String outro) {
        return semAcento(um).equals(semAcento(outro));
    }

    private static String semAcento(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
