package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Regras do jogo que o Mestre troca. Sem linha, tudo ligado e sem faixas de peso. */
@Entity
@Table(name = "regras_jogo")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class RegrasJogo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jogo_id", nullable = false, unique = true)
    private Jogo jogo;

    /** Nomes de ParteDoJogo; nome desconhecido fica guardado e é ignorado. */
    @Convert(converter = ConjuntoDeNomesConverter.class)
    @Column(name = "partes_desligadas", columnDefinition = "TEXT")
    @Builder.Default
    private Set<String> partesDesligadas = new LinkedHashSet<>();

    /** Penalidades por excesso de peso. Vazio: não há penalidade. */
    @Convert(converter = FaixasCargaConverter.class)
    @Column(name = "faixas_carga", columnDefinition = "TEXT")
    @Builder.Default
    private List<FaixaCarga> faixasCarga = new ArrayList<>();

    /** Só as células da tabela de NPC que o Mestre mudou. */
    @Convert(converter = TabelaNpcConverter.class)
    @Column(name = "tabela_npc", columnDefinition = "TEXT")
    @Builder.Default
    private List<CelulaNpc> tabelaNpc = new ArrayList<>();

    /** Nulo é verdadeiro. */
    @Column(name = "dano_membro_afeta_vida")
    private Boolean danoMembroAfetaVidaTotal;

    /** O dano que passa do membro continua na vida. Nulo é falso: se perde. */
    @Column(name = "dano_excedente_continua")
    private Boolean danoExcedenteContinua;

    /** Subir de nível recupera vida e essência. Nulo é verdadeiro. */
    @Column(name = "subir_nivel_recupera")
    private Boolean subirNivelRecupera;

    /** Faces do dado dos testes. Nulo é 20. */
    @Column(name = "dado_teste")
    private Integer dadoTeste;

    /** Nulo é falso: conta liberada entra direto. */
    @Column(name = "entrada_com_aprovacao")
    private Boolean entradaComAprovacao;

    /** Nulo é POR_NIVEL. */
    @Enumerated(EnumType.STRING)
    @Column(name = "modo_custo_vantagem", length = 20)
    private ModoCustoVantagem modoCustoVantagem;

    /** Nulo é falso: jogo que já existia não ganha a Influência sozinho. */
    @Column(name = "influencia_ligada")
    private Boolean influenciaLigada;

    /** Nulo é a tabela de fábrica. */
    @Convert(converter = ConfigInfluenciaConverter.class)
    @Column(name = "influencia", columnDefinition = "TEXT")
    private ConfigInfluencia influencia;

    /** Regras da luta; nulo é o padrão. */
    @Convert(converter = ConfigConflitoConverter.class)
    @Column(name = "conflito", columnDefinition = "TEXT")
    private ConfigConflito conflito;

    /** Nulo é falso: ferramenta opcional. */
    @Column(name = "badalares_ligados")
    private Boolean badalaresLigados;

    /** Nulo é desligada. */
    @Column(name = "mesa_online_ligada")
    private Boolean mesaOnlineLigada;

    /** Nulo é NIVEL_DO_DONO. */
    @Enumerated(EnumType.STRING)
    @Column(name = "evolucao_companheiro", length = 20)
    private EvolucaoCompanheiro evolucaoCompanheiro;

    /** Nulo é JOGADOR_ADICIONA. */
    @Enumerated(EnumType.STRING)
    @Column(name = "entrega_habilidade", length = 20)
    private EntregaHabilidade entregaHabilidade;

    /** Jogadores passam itens entre si. Nulo é verdadeiro. */
    @Column(name = "jogadores_passam_itens")
    private Boolean jogadoresPassamItens;

    /** Jogador tira pontos já distribuídos. Nulo é verdadeiro. */
    @Column(name = "jogador_redistribui_pontos")
    private Boolean jogadorRedistribuiPontos;

    /** Como o jogador pega item. Nulo é LIVRE. */
    @Enumerated(EnumType.STRING)
    @Column(name = "modo_pegar_item", length = 20)
    private ModoPegarItem modoPegarItem;

    /** Jogador soma dinheiro na própria ficha. Nulo é verdadeiro. */
    @Column(name = "jogador_soma_dinheiro")
    private Boolean jogadorSomaDinheiro;

    /** Jogador usa o curar tudo. Nulo é verdadeiro. */
    @Column(name = "jogador_cura_tudo")
    private Boolean jogadorCuraTudo;

    /** Jogador vê os itens que só o Mestre entrega. Nulo é verdadeiro. */
    @Column(name = "jogador_ve_itens_do_mestre")
    private Boolean jogadorVeItensDoMestre;

    /** Depois de escolhido, só o Mestre muda o número da sorte. Nulo é falso. */
    @Column(name = "numero_sorte_travado")
    private Boolean numeroSorteTravado;

    /** Companheiros em jogo por ficha. Nulo é sem limite. */
    @Column(name = "limite_companheiros")
    private Integer limiteCompanheiros;

    /** Nulo: a escada padrão. A quantidade de etapas é o limite. */
    @Convert(converter = EtapasRenascimentoConverter.class)
    @Column(name = "etapas_renascimento", columnDefinition = "TEXT")
    private List<EtapaRenascimento> etapasRenascimento;

    @Convert(converter = EtapasRenascimentoConverter.class)
    @Column(name = "etapas_ascensao", columnDefinition = "TEXT")
    private List<EtapaRenascimento> etapasAscensao;

    /** Máximo de Glória de um ciclo. Nulo é 10. */
    @Column(name = "gloria_por_ciclo")
    private Integer gloriaPorCiclo;

    /** Glória para passar de uma ascensão à seguinte. Nulo é 10; 0 não exige. */
    @Column(name = "gloria_para_ascender")
    private Integer gloriaParaAscender;

    /** Faces do dado que cada atributo ganha na base ao renascer. Nulo é 6; 0 não dá. */
    @Column(name = "renascer_dado_base")
    private Integer renascerDadoBase;

    /** Pontos de vantagem a mais ao renascer. Nulo é 20. */
    @Column(name = "renascer_pontos_vantagem")
    private Integer renascerPontosVantagem;

    /** Pontos para distribuir em Outros ao renascer. Nulo é 20. */
    @Column(name = "renascer_pontos_outros")
    private Integer renascerPontosOutros;

    /** Por cento a mais de XP que cada nível pede, por renascimento. Nulo é 0. */
    @Column(name = "renascer_xp_a_mais")
    private Integer renascerXpAMais;

    /** Cada 20 natural dá uma prospecção. Nulo é verdadeiro. */
    @Column(name = "ganha_com_20")
    private Boolean ganhaCom20;

    /** O que sobrou da sessão se perde quando ela é encerrada. Nulo é verdadeiro. */
    @Column(name = "perde_no_fim")
    private Boolean perdeNoFim;

    /** Quem renasceu cumpre o nível do item pelo maior já alcançado. Nulo é verdadeiro. */
    @Column(name = "renascido_cumpre_nivel_item")
    private Boolean renascidoCumpreNivelDoItem;

    /** Nos três papéis, nulo é o atributo da sigla (VIG, SAB, FOR). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atributo_vida_id")
    private AtributoConfig atributoVida;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atributo_essencia_id")
    private AtributoConfig atributoEssencia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atributo_carga_id")
    private AtributoConfig atributoCarga;
}
