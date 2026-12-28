package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Representa um jogo/campanha de RPG.
 *
 * @author Carlos Demétrio
 */
@Entity
@Table(name = "jogos")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jogo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = ValidationMessages.Jogo.NOME_OBRIGATORIO)
    @Size(min = ValidationMessages.Limites.JOGO_NOME_MIN,
          max = ValidationMessages.Limites.JOGO_NOME_MAX,
          message = ValidationMessages.Jogo.NOME_TAMANHO)
    @Column(nullable = false, length = ValidationMessages.Limites.JOGO_NOME_MAX)
    private String nome;

    @Size(max = ValidationMessages.Limites.JOGO_DESCRICAO_MAX,
          message = ValidationMessages.Jogo.DESCRICAO_TAMANHO)
    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Size(max = ValidationMessages.Limites.JOGO_IMAGEM_URL_MAX,
          message = ValidationMessages.Jogo.IMAGEM_URL_TAMANHO)
    @Column(name = "imagem_url", length = ValidationMessages.Limites.JOGO_IMAGEM_URL_MAX)
    private String imagemUrl;

    @Column(name = "data_inicio")
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    /**
     * Indica se este é o jogo atualmente selecionado pelo mestre.
     * REGRA: Apenas 1 jogo pode ter jogoAtivo=true por mestre por vez.
     * Campo 'ativo' da BaseEntity indica se o jogo está ativo (soft delete).
     */
    @Column(name = "jogo_ativo", nullable = false)
    @Builder.Default
    private Boolean jogoAtivo = false;

    /**
     * Versão das regras do jogo: o aparelho só baixa o pacote de novo quando ela muda. Só soma
     * pelo {@code JogoRepository.somarVersaoRegras}; gravar o jogo não a altera.
     */
    @Column(name = "versao_regras", updatable = false, columnDefinition = "bigint default 0 not null")
    @Builder.Default
    private Long versaoRegras = 0L;

    /**
     * Quando o jogo recebeu as habilidades prontas; nulo é ainda não. Jogo novo já nasce com ela; depois,
     * só o {@code JogoRepository.marcarHabilidadesProntas} grava. Outro conteúdo pronto ganha a própria marca.
     */
    @Column(name = "habilidades_prontas_em", updatable = false)
    private java.time.LocalDateTime habilidadesProntasEm;

    /** Quando o jogo recebeu as classes de raça prontas; mesmas regras de {@link #habilidadesProntasEm}. */
    @Column(name = "classes_raciais_prontas_em", updatable = false)
    private java.time.LocalDateTime classesRaciaisProntasEm;

    /** Quando saíram do jogo as 12 classes comuns; mesmas regras de {@link #habilidadesProntasEm}. */
    @Column(name = "classes_comuns_retiradas_em", updatable = false)
    private java.time.LocalDateTime classesComunsRetiradasEm;

    /** Quando os itens prontos passaram a pedir atributo no lugar do nível; mesmas regras de {@link #habilidadesProntasEm}. */
    @Column(name = "itens_por_atributo_em", updatable = false)
    private java.time.LocalDateTime itensPorAtributoEm;

    /** Quando o item antigo "Kit de Aventureiro" virou peças; mesmas regras de {@link #habilidadesProntasEm}. */
    @Column(name = "kit_antigo_trocado_em", updatable = false)
    private java.time.LocalDateTime kitAntigoTrocadoEm;

    /**
     * Participantes do jogo (Mestre + Jogadores).
     */
    @OneToMany(mappedBy = "jogo", cascade = CascadeType.ALL, orphanRemoval = true,fetch = FetchType.LAZY)
    @Builder.Default
    private Set<JogoParticipante> participantes = new HashSet<>();

    /** Jogadores com participação aprovada (Mestre, pendentes, rejeitados e banidos não contam). */
    public int contarJogadoresAprovados() {
        return participantes == null ? 0 : (int) participantes.stream()
                .filter(p -> p.isActive() && p.getRole() == RoleJogo.JOGADOR && p.getStatus() == StatusParticipante.APROVADO)
                .count();
    }


}
