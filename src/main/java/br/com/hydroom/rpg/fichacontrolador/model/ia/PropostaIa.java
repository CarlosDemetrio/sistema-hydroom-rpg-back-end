package br.com.hydroom.rpg.fichacontrolador.model.ia;

import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/**
 * Lote de mudanças de cadastro que só vale depois que o Mestre aplica no site.
 *
 * <p>{@code antes} e {@code depois} são listas JSON do mesmo tamanho, alinhadas por posição: cada uma
 * tem tipo, nome e dados do registro naquele momento, com dados nulos onde ele não existe.</p>
 */
@Entity
@Table(name = "propostas_ia", indexes = @Index(name = "idx_proposta_ia_jogo", columnList = "jogo_id"))
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropostaIa extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    /** Quem pediu, pela IA ou pelo site. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "origem_nome", nullable = false, length = 100)
    private String origemNome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StatusPropostaIa status = StatusPropostaIa.PENDENTE;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String operacoes;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String antes;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String depois;

    /** O que a IA disse que faz. A tela mostra o antes e o depois, que são nossos. */
    @Column(length = 500)
    private String resumo;

    @Column(name = "fichas_afetadas", nullable = false)
    private Integer fichasAfetadas;

    /** A versão das regras quando a prévia foi feita. */
    @Column(name = "versao_regras", nullable = false)
    private Long versaoRegras;

    @Column(name = "aplicada_em")
    private LocalDateTime aplicadaEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aplicada_por")
    private Usuario aplicadaPor;

    /** Id da proposta que esta desfaz. */
    @Column(name = "desfaz_de")
    private Long desfazDe;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    /** O status que vale agora: pendente vencida é EXPIRADA. */
    public StatusPropostaIa situacao() {
        return status == StatusPropostaIa.PENDENTE && !LocalDateTime.now().isBefore(expiraEm)
                ? StatusPropostaIa.EXPIRADA : status;
    }
}
