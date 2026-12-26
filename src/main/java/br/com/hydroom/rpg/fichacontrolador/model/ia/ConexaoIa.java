package br.com.hydroom.rpg.fichacontrolador.model.ia;

import com.fasterxml.jackson.annotation.JsonIgnore;
import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/**
 * Uma IA ligada a um jogo por um Mestre. Existir não basta para valer: isso é conferido a cada pedido,
 * no banco.
 *
 * <p>Sem {@code toString}: o resumo do segredo não pode ir para log.</p>
 */
@Entity
@Table(name = "conexoes_ia", indexes = @Index(name = "idx_conexao_ia_usuario", columnList = "usuario_id"))
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConexaoIa extends BaseEntity {

    public static final int NOME_MAX = 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @Column(nullable = false, length = NOME_MAX)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelConexaoIa nivel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoConexaoIa tipo;

    /** SHA-256 da chave, em hexadecimal. Só em CHAVE. A chave em si não é guardada. */
    @JsonIgnore
    @Column(name = "segredo_resumo", unique = true, length = 64)
    private String segredoResumo;

    /** Fim da chave, para a pessoa reconhecer qual é. */
    @Column(length = 4)
    private String final4;

    /** Só em OAUTH. */
    @Column(name = "cliente_id", length = 255)
    private String clienteId;

    /** Só em OAUTH: a autorização que guarda os tokens. É apagada quando a conexão é revogada. */
    @JsonIgnore
    @Column(name = "autorizacao_id", length = 100)
    private String autorizacaoId;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    /** Aproximado: gravado no máximo a cada 5 minutos. */
    @Column(name = "ultimo_uso")
    private LocalDateTime ultimoUso;

    @Column(name = "revogada_em")
    private LocalDateTime revogadaEm;
}
