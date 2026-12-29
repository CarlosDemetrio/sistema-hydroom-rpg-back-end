package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.PosicaoNoCorpo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.QuantiaInteira;
import tools.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.FocoNpc;
import br.com.hydroom.rpg.fichacontrolador.model.CelulaNpc;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.PercentualNpcAceito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SubcategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resposta do export de configurações de um jogo.
 * Contém todas as configurações sem IDs (portável entre jogos); referências são por nome.
 */
public record ConfigExportResponse(
        String jogoNome,
        List<AtributoExport> atributos,
        List<TipoAptidaoExport> tiposAptidao,
        List<AptidaoExport> aptidoes,
        List<BonusExport> bonus,
        List<ClasseExport> classes,
        List<DadoProspeccaoExport> dadosProspeccao,
        List<GeneroExport> generos,
        List<IndoleExport> indoles,
        List<MembroCorpoExport> membrosCorpo,
        List<NivelExport> niveis,
        List<PresencaExport> presencas,
        List<RacaExport> racas,
        List<VantagemExport> vantagens,
        List<CategoriaVantagemExport> categoriasVantagem,
        List<PontosVantagemExport> pontosVantagem,
        List<RaridadeExport> raridades,
        List<TipoItemExport> tiposItem,
        List<ItemExport> itens,
        List<HabilidadeExport> habilidades,
        List<DificuldadeNpcExport> dificuldadesNpc,
        RegrasExport regras
,
        List<MoedaExport> moedas,
        List<CondicaoExport> condicoes,
        List<CompanheiroModeloExport> modelosCompanheiro,
        List<KitExport> kits,
        List<BadalarExport> badalares) {
    public record KitExport(
            @NotBlank @Size(max = 100) String nome,
            @Size(max = 500) String descricao,
            @Size(max = 80) @Pattern(regexp = "^[a-z0-9-]+/[a-z0-9-]+$", message = "Ícone inválido") String icone,
            Integer ordemExibicao,
            @Size(max = 40) List<@NotNull @Valid KitItemExport> pecas
    ) {}

    public record KitItemExport(@NotBlank String itemNome, @NotNull @Min(1) @Max(99) Integer quantidade) {}

    public record CondicaoExport(String nome, String descricao, String cor,
            br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao duracaoTipo, Integer duracaoRodadas,
            Boolean acumula, Boolean jogadorPodeAplicar, Integer danoPorRodada, Integer ordemExibicao,
            List<@NotNull EfeitoCondicaoExport> efeitos) {}

    public record EfeitoCondicaoExport(
            br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito alvo, String alvoNome, Integer valor) {}

    /** Partes desligadas por nome de ParteDoJogo; nome desconhecido é ignorado. */
    public record RegrasExport(
            List<String> partesDesligadas,
            Boolean danoMembroAfetaVidaTotal,
            /* Nulo em arquivo antigo: as faixas do jogo ficam como estão */
            List<@NotNull @Valid FaixaCargaExport> faixasCarga,
            /* Nulo em arquivo antigo: o modo do jogo fica como está */
            ModoCustoVantagem modoCustoVantagem,
            /* Abreviação do atributo escolhido; nulo sem escolha, e o jogo de destino fica como está */
            String atributoVida,
            String atributoEssencia,
            String atributoCarga,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean subirNivelRecupera,
            /* Nulo em arquivo antigo: o dado do jogo fica como está */
            Integer dadoTeste,
            /* Nulo em arquivo antigo e quando o jogo usa o padrão: a escada do jogo fica como está */
            @Valid RenascimentoExport renascimento,
            /* Nulos em arquivo antigo: as escolhas do jogo ficam como estão. Limite 0 é sem limite */
            br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro evolucaoCompanheiro,
            Integer limiteCompanheiros,
            /* Só as células mudadas; nulo em arquivo antigo e sem mudança: a tabela do jogo fica como está */
            List<@NotNull CelulaNpc> tabelaNpc,
            /* Nulo em arquivo antigo: a Influência do jogo fica como está */
            InfluenciaExport influencia,
            /* Só vem verdadeiro: ligar os Badalares. Nulo deixa como está */
            Boolean badalaresLigados,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean danoExcedenteContinua,
            br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade entregaHabilidade,
            /* Nulo em arquivo antigo e quando o jogo usa o padrão: as regras da luta ficam como estão */
            br.com.hydroom.rpg.fichacontrolador.model.ConfigConflito conflito,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean jogadoresPassamItens,
            Boolean renascidoCumpreNivelDoItem,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean jogadorRedistribuiPontos,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem modoPegarItem,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean jogadorSomaDinheiro,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean jogadorCuraTudo,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean jogadorVeItensDoMestre,
            /* Nulo em arquivo antigo: a escolha do jogo fica como está */
            Boolean numeroSorteTravado
    ) {
        public RegrasExport(List<String> partesDesligadas, Boolean danoMembroAfetaVidaTotal,
                            List<FaixaCargaExport> faixasCarga) {
            this(partesDesligadas, danoMembroAfetaVidaTotal, faixasCarga, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                    null, null, null, null, null, null);
        }
    }

    /** Config nula: o jogo usa a tabela de fábrica. */
    public record InfluenciaExport(boolean ligada, br.com.hydroom.rpg.fichacontrolador.model.ConfigInfluencia config) {}

    /** Lista nula: a do jogo de destino fica como está. */
    public record RenascimentoExport(
            @Size(max = 20) List<@NotNull @Valid EtapaExport> renascimento,
            @Size(max = 20) List<@NotNull @Valid EtapaExport> ascensao,
            @Min(0) @Max(999) Integer gloriaPorCiclo,
            @Min(0) @Max(999) Integer gloriaParaAscender,
            Boolean ganhaCom20,
            Boolean perdeNoFim,
            /* Nulos em arquivo antigo: os do jogo ficam como estão */
            @Min(0) @Max(100) Integer renascerDadoBase,
            @Min(0) @Max(999) Integer renascerPontosVantagem,
            @Min(0) @Max(999) Integer renascerPontosOutros,
            @Min(0) @Max(999) Integer renascerXpAMais) {

        public RenascimentoExport(List<EtapaExport> renascimento, List<EtapaExport> ascensao, Integer gloriaPorCiclo,
                                  Integer gloriaParaAscender, Boolean ganhaCom20, Boolean perdeNoFim) {
            this(renascimento, ascensao, gloriaPorCiclo, gloriaParaAscender, ganhaCom20, perdeNoFim, null, null, null, null);
        }
    }

    public record EtapaExport(String dadoNome, @Min(0) @Max(100) Integer maximo) {}

    public record FaixaCargaExport(Integer aPartirDe, List<@NotNull @Valid PenalidadeCargaExport> penalidades) {}

    public record PenalidadeCargaExport(
            br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito alvo, String alvoNome, Integer valor) {}

    public record AtributoExport(
            String nome,
            String abreviacao,
            String descricao,
            String formulaImpeto,
            String descricaoImpeto,
            Integer valorMinimo,
            Integer valorMaximo,
            Integer ordemExibicao
    ) {}

    public record TipoAptidaoExport(
            String nome,
            String descricao,
            Integer ordemExibicao
    ) {}

    public record AptidaoExport(
            String nome,
            String descricao,
            String tipoAptidaoNome,
            Integer ordemExibicao,
            List<RequisitoDeAptidaoExport> requisitos
    ) {}

    public record RequisitoDeAptidaoExport(
            Integer grupo,
            TipoPreRequisito tipo,
            String vantagemNome,
            String racaNome,
            String classeNome,
            String atributoNome,
            String aptidaoNome,
            Integer nivelMinimo,
            Integer valorMinimo
    ) {}

    public record BonusExport(
            String nome,
            String descricao,
            String sigla,
            String formulaBase,
            Integer ordemExibicao
    ) {}

    public record ClasseExport(
            String nome,
            String descricao,
            Integer ordemExibicao,
            List<@NotNull @Valid ClasseBonusExport> bonus,
            List<@NotNull @Valid ClasseAptidaoBonusExport> aptidaoBonus,
            List<@NotNull @Valid PontosNivelExport> pontos,
            List<@NotNull @Valid VantagemPreDefinidaExport> vantagensPreDefinidas,
            List<@NotNull @Valid EquipamentoInicialExport> equipamentosIniciais,
            List<@NotNull @Valid DinheiroExport> dinheiroInicial,
            List<String> racas,
            Boolean insolita) {

        /** Arquivo de antes das raças da classe. */
        public ClasseExport(String nome, String descricao, Integer ordemExibicao, List<ClasseBonusExport> bonus,
                            List<ClasseAptidaoBonusExport> aptidaoBonus, List<PontosNivelExport> pontos,
                            List<VantagemPreDefinidaExport> vantagensPreDefinidas,
                            List<EquipamentoInicialExport> equipamentosIniciais, List<DinheiroExport> dinheiroInicial) {
            this(nome, descricao, ordemExibicao, bonus, aptidaoBonus, pontos, vantagensPreDefinidas,
                    equipamentosIniciais, dinheiroInicial, null, null);
        }
    }

    public record DadoProspeccaoExport(
            String nome,
            String descricao,
            Integer numeroFaces,
            Integer ordemExibicao
    ) {}

    public record GeneroExport(
            String nome,
            String descricao,
            Integer ordemExibicao
    ) {}

    public record IndoleExport(
            String nome,
            String descricao,
            Integer ordemExibicao
    ) {}

    public record MembroCorpoExport(
            String nome,
            BigDecimal porcentagemVida,
            Integer ordemExibicao,
            /* A gravada; nula: vem do nome */
            PosicaoNoCorpo posicao
    ) {
        public MembroCorpoExport(String nome, BigDecimal porcentagemVida, Integer ordemExibicao) {
            this(nome, porcentagemVida, ordemExibicao, null);
        }
    }

    public record NivelExport(
            Integer nivel,
            Long xpNecessaria,
            Integer pontosAtributo,
            Integer pontosAptidao,
            Integer limitadorAtributo,
            Boolean permitirRenascimento
    ) {}

    public record PresencaExport(
            String nome,
            String descricao,
            Integer ordemExibicao
    ) {}

    public record RacaExport(
            String nome,
            String descricao,
            Integer ordemExibicao,
            List<@NotNull @Valid RacaBonusExport> bonusAtributos,
            List<String> classesPermitidas,
            List<@NotNull @Valid PontosNivelExport> pontos,
            List<@NotNull @Valid VantagemPreDefinidaExport> vantagensPreDefinidas,
            AparenciaRacaExport aparencia,
            List<@NotNull @Valid EquipamentoInicialExport> equipamentosIniciais,
            List<@NotNull @Valid DinheiroExport> dinheiroInicial) {}

    /** Nulo em arquivo exportado antes de a raça ter aparência. */
    public record AparenciaRacaExport(
            Integer alturaMin,
            Integer alturaMax,
            Integer idadeMin,
            Integer idadeMax,
            BigDecimal pesoMin,
            BigDecimal pesoMax,
            List<String> coresOlhos,
            List<String> coresCabelo,
            List<String> coresPele
    ) {}

    public record VantagemExport(
            String nome,
            String descricao,
            String sigla,
            Integer nivelMaximo,
            String formulaCusto,
            String descricaoEfeito,
            Integer ordemExibicao,
            TipoVantagem tipoVantagem,
            String categoriaNome,
            List<@NotNull @Valid VantagemEfeitoExport> efeitos,
            List<@NotNull @Valid PreRequisitoExport> preRequisitos,
            Boolean permiteEscolhaJogador,
            Integer pontosDevolvidos,
            Boolean soDeItem
    ) {}

    public record ClasseBonusExport(String bonusNome, BigDecimal valorPorNivel) {}

    public record ClasseAptidaoBonusExport(String aptidaoNome, Integer bonus) {}

    public record RacaBonusExport(String atributoNome, Integer bonus) {}

    public record PontosNivelExport(Integer nivel, Integer pontosAtributo, Integer pontosVantagem) {}

    public record VantagemPreDefinidaExport(Integer nivel, String vantagemNome) {}

    public record EquipamentoInicialExport(String itemNome, Boolean obrigatorio, Integer grupoEscolha, Integer quantidade) {}

    public record VantagemEfeitoExport(
            TipoEfeito tipoEfeito,
            String atributoNome,
            String aptidaoNome,
            String bonusNome,
            String membroNome,
            BigDecimal valorFixo,
            BigDecimal valorPorNivel,
            String formula,
            String descricaoEfeito,
            String dadoNome,
            String dadoFaces,
            Boolean dadoReinicia
    ) {}

    public record PreRequisitoExport(
            TipoPreRequisito tipo,
            String vantagemNome,
            String racaNome,
            String classeNome,
            String atributoNome,
            String aptidaoNome,
            Integer nivelMinimo,
            Integer valorMinimo,
            String bonusNome
    ) {}

    public record CategoriaVantagemExport(String nome, String descricao, String cor, Integer ordemExibicao) {}

    public record PontosVantagemExport(Integer nivel, Integer pontosGanhos) {}

    public record RaridadeExport(
            String nome,
            String cor,
            Integer ordemExibicao,
            Boolean podeJogadorAdicionar,
            Integer bonusAtributoMin,
            Integer bonusAtributoMax,
            Integer bonusDerivadoMin,
            Integer bonusDerivadoMax,
            String descricao
    ) {}

    public record TipoItemExport(
            String nome,
            CategoriaItem categoria,
            SubcategoriaItem subcategoria,
            Boolean requerDuasMaos,
            Integer ordemExibicao,
            String descricao
    ) {}

    public record ItemExport(
            String nome,
            String raridadeNome,
            String tipoNome,
            BigDecimal peso,
            Integer valor,
            Integer duracaoPadrao,
            Integer nivelMinimo,
            String propriedades,
            String descricao,
            Integer ordemExibicao,
            List<@NotNull @Valid ItemEfeitoExport> efeitos,
            List<@NotNull @Valid ItemRequisitoExport> requisitos,
            List<String> tags,
            @Size(max = 80) @Pattern(regexp = "^[a-z0-9-]+/[a-z0-9-]+$", message = "Ícone inválido") String icone
    ) {}

    public record ItemEfeitoExport(
            TipoItemEfeito tipoEfeito,
            String atributoNome,
            String aptidaoNome,
            String bonusNome,
            Integer valorFixo,
            String formula,
            String descricaoEfeito,
            AlvoEfeito alvoFormula,
            String dadoNome,
            Integer dadoFaces,
            Integer dadoQuantidade,
            String vantagemNome,
            Integer vantagemNivel,
            String condicaoNome,
            /** Da lista do jogo; a escrita só no item vai em {@code habilidadePropria}. */
            String habilidadeNome,
            HabilidadePropriaExport habilidadePropria
    ) {}

    public record HabilidadePropriaExport(String nome, String dano, String descricao, Integer custo) {}

    public record ItemRequisitoExport(TipoRequisito tipo, String alvo, Integer valorMinimo) {}

    public record HabilidadeExport(String nome, String descricao, String danoEfeito, Integer ordemExibicao,
            @jakarta.validation.constraints.Min(value = 0, message = br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
            @jakarta.validation.constraints.Max(value = br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages.Limites.CUSTO_ESSENCIA_MAX, message = br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
            Integer custoEssencia,
            List<String> tags,
            List<String> badalares,
            /* Nomes; nulos em arquivo antigo */
            List<String> classes,
            Integer nivelMinimo,
            String evoluiDe) {

        public HabilidadeExport(String nome, String descricao, String danoEfeito, Integer ordemExibicao,
                Integer custoEssencia, List<String> tags, List<String> badalares) {
            this(nome, descricao, danoEfeito, ordemExibicao, custoEssencia, tags, badalares, null, null, null);
        }
    }

    public record BadalarExport(
            String nome, String descricao, br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar tipo,
            @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(999) Integer custoAtivacao,
            @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(999) Integer custoTurno,
            String bonusUsados, String bonusConcedido,
            String efeitoEscala, String contramedida, String treino, Integer ordemExibicao) {}

    public record DificuldadeNpcExport(
            String nome,
            String descricao,
            FocoNpc foco,
            Integer ordemExibicao,
            List<@NotNull @Valid ValorAtributoExport> valoresAtributo,
            @PercentualNpcAceito Integer percentual
    ) {}

    public record ValorAtributoExport(String atributoNome, Integer valorBase) {}

    public record CompanheiroModeloExport(
            @Size(max = 40, message = "O nome do modelo de companheiro tem no máximo 40 caracteres") String nome,
            @Size(max = 500, message = "A descrição do modelo de companheiro tem no máximo 500 caracteres") String descricao,
            Integer ordemExibicao,
            List<@NotNull @Valid ModeloAtributoExport> valoresAtributo) {}

    public record ModeloAtributoExport(
            String atributoNome,
            @Min(value = 0, message = "O valor base não pode ser negativo")
            @Max(value = 9999, message = "O valor base vai até 9999") Integer valorBase,
            @Min(value = 0, message = "O crescimento por nível vai de 0 a 20")
            @Max(value = 20, message = "O crescimento por nível vai de 0 a 20") Integer porNivel) {}

    public record MoedaExport(String nome, String cor, Integer ordemExibicao, @JsonDeserialize(using = QuantiaInteira.class) Long relacao, Boolean precoCatalogo) {}

    public record DinheiroExport(String moedaNome, @JsonDeserialize(using = QuantiaInteira.class) Long quantidade) {}
}
