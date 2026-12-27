package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;
import java.util.ArrayList;
import org.hibernate.annotations.DynamicUpdate;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * Entidade que representa uma ficha de personagem de RPG.
 * Totalmente normalizada - dados configuráveis armazenados em tabelas relacionadas.
 */
@Entity
// Só as colunas mudadas: gravação do jogador não devolve o XP que o Mestre deu nesse meio tempo
@DynamicUpdate
@Table(name = "fichas", indexes = {
    @Index(name = "idx_ficha_jogo", columnList = "jogo_id"),
    @Index(name = "idx_ficha_jogador", columnList = "jogador_id"),
    @Index(name = "idx_ficha_nome", columnList = "nome"),
    @Index(name = "idx_ficha_is_npc", columnList = "is_npc"),
    @Index(name = "idx_ficha_dono", columnList = "dono_ficha_id")
})
// Ficha de jogo excluído não existe: toda leitura responde "não encontrado", sem apagar nada
@SQLRestriction("deleted_at IS NULL AND EXISTS "
        + "(SELECT 1 FROM jogos j WHERE j.id = jogo_id AND j.deleted_at IS NULL)")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ficha extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Jogo é obrigatório")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogo_id", nullable = false)
    private Jogo jogo;

    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    /**
     * ID do jogador dono da ficha. Null para NPCs.
     */
    @Column(name = "jogador_id")
    private Long jogadorId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raca_id")
    private Raca raca;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classe_id")
    private ClassePersonagem classe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "genero_id")
    private GeneroConfig genero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indole_id")
    private IndoleConfig indole;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "presenca_id")
    private PresencaConfig presenca;

    @Min(value = 1, message = "Nível mínimo é 1")
    @Builder.Default
    @Column(name = "nivel", nullable = false)
    private Integer nivel = 1;

    @Min(value = 0, message = "XP mínima é 0")
    @Builder.Default
    @Column(name = "xp", nullable = false)
    private Long xp = 0L;

    @Min(value = 0, message = "Renascimentos mínimo é 0")
    @Builder.Default
    @Column(name = "renascimentos", nullable = false)
    private Integer renascimentos = 0;

    /** Nulo é 0. */
    @Column(name = "ascensoes")
    private Integer ascensoes;

    /** Pontos de ciclos anteriores, que somam aos da tabela. Nulo é 0. */
    @Column(name = "pontos_atributo_guardados")
    private Integer pontosAtributoGuardados;

    @Column(name = "pontos_aptidao_guardados")
    private Integer pontosAptidaoGuardados;

    @Column(name = "pontos_vantagem_guardados")
    private Integer pontosVantagemGuardados;

    /** De 1 às faces do dado dos testes; nulo se ninguém definiu. */
    @Column(name = "numero_sorte")
    private Integer numeroSorte;

    @Builder.Default
    @Column(name = "is_npc", nullable = false)
    private boolean isNpc = false;

    /**
     * Descrição textual livre do personagem/NPC.
     * Opcional — especialmente útil para descrever NPCs.
     */
    @Size(max = 2000, message = "Descrição deve ter no máximo 2000 caracteres")
    @Column(name = "descricao", columnDefinition = "TEXT")
    private String descricao;

    /**
     * Indica se este NPC está visível na listagem de fichas para os Jogadores.
     * Relevante apenas quando isNpc=true.
     * Visibilidade de stats completos é controlada por FichaVisibilidade.
     */
    @Builder.Default
    @Column(name = "visivel_globalmente", nullable = false)
    private boolean visivelGlobalmente = false;

    /**
     * Status da ficha.
     * RASCUNHO = criada mas incompleta; COMPLETA = todos os campos obrigatórios preenchidos.
     */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private FichaStatus status = FichaStatus.RASCUNHO;

    /** O Mestre pulou o kit inicial deste NPC. Anulável: fichas antigas não têm o valor. */
    @Column(name = "kit_pulado")
    private Boolean kitPulado;

    /** Cópia de ficha que já tinha saído do rascunho: é igual à original, sem receber nem cobrar kit. */
    @Column(name = "kit_fechado")
    private Boolean kitFechado;

    /** O título que aparece junto do nome: no máximo um dos dois. Sem FK; o que sumiu não aparece. */
    @Column(name = "titulo_exibido_vantagem_id")
    private Long tituloExibidoVantagemId;

    @Column(name = "titulo_exibido_avulso_id")
    private Long tituloExibidoAvulsoId;

    @Builder.Default
    @Convert(converter = ListaTextoConverter.class)
    @Column(name = "tags", columnDefinition = "TEXT")
    private List<String> tags = new ArrayList<>();

    /** Id da ficha a que este companheiro pertence. Nulo: personagem ou NPC comum. */
    @Column(name = "dono_ficha_id")
    private Long donoFichaId;

    /** O que ele é ("Águia"). Só em companheiro. */
    @Column(name = "tipo_companheiro", length = 40)
    private String tipoCompanheiro;

    /** Modelo de onde o companheiro saiu, que diz quanto ele cresce por nível. Nulo: feito à mão. */
    @Column(name = "modelo_companheiro_id")
    private Long modeloCompanheiroId;

    /** Só em NPC e companheiro: o Mestre liberou pôr pontos além do que a ficha tem. Nulo: travado. */
    @Column(name = "sem_limite_de_pontos")
    private Boolean semLimiteDePontos;

    public boolean ehCompanheiro() {
        return donoFichaId != null;
    }

    /** Sem saldo nem limitador: só NPC e companheiro que o Mestre liberou. */
    public boolean semSaldoDePontos() {
        return (isNpc || ehCompanheiro()) && Boolean.TRUE.equals(semLimiteDePontos);
    }
}
