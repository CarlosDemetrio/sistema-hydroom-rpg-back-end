package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.service.PapeisDeAtributo.Papel;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import java.util.function.Function;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.service.metricas.Medidas;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Service responsável pelo cálculo de valores derivados da Ficha.
 *
 * <p>Recalcula: totais de atributos, ímpeto, base de bônus, vida, vida por membro,
 * essência e ameaça. Não persiste nada - apenas atualiza os campos das entidades
 * recebidas.</p>
 *
 * <p>Sequência de recálculo:</p>
 * <ol>
 *   <li>Reset de campos deriváveis (idempotência)</li>
 *   <li>Bônus raciais em FichaAtributo.outros (GAP-CALC-03)</li>
 *   <li>Bônus de classe em FichaBonus.classe (GAP-CALC-01)</li>
 *   <li>Bônus de classe em FichaAptidao.classe (GAP-CALC-02)</li>
 *   <li>Totais de atributos e ímpeto</li>
 *   <li>Totais de bônus derivados</li>
 *   <li>Vida, membros, essência, ameaça</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FichaCalculationService {

    private final FormulaEvaluatorService formulaEvaluatorService;

    // ==================== ATRIBUTOS ====================

    /**
     * Recalcula o total de um atributo: base + nivel + outros.
     */
    public int calcularTotalAtributo(FichaAtributo atributo) {
        atributo.recalcularTotal();
        return atributo.getTotal();
    }

    /**
     * Calcula o ímpeto de um atributo usando a fórmula do AtributoConfig.
     * Se fórmula nula ou em branco, retorna 0.0.
     */
    public double calcularImpeto(FichaAtributo atributo, AtributoConfig config) {
        String formula = config.getFormulaImpeto();
        if (formula == null || formula.isBlank()) {
            atributo.setImpeto(0.0);
            return 0.0;
        }
        try {
            double impeto = formulaEvaluatorService.calcularImpeto(formula, atributo.getTotal());
            atributo.setImpeto(impeto);
            return impeto;
        } catch (Exception e) {
            Medidas.falhaDeCalculo(Medidas.Calculo.IMPETO);
            log.warn("Erro ao calcular ímpeto para atributo {}: {}", config.getNome(), e.getMessage());
            atributo.setImpeto(0.0);
            return 0.0;
        }
    }

    /**
     * Recalcula total e ímpeto de todos os atributos.
     */
    public void recalcularAtributos(List<FichaAtributo> atributos) {
        for (FichaAtributo atributo : atributos) {
            calcularTotalAtributo(atributo);
            if (atributo.getAtributoConfig() != null) {
                calcularImpeto(atributo, atributo.getAtributoConfig());
            }
        }
    }

    // ==================== BÔNUS ====================

    /**
     * Constrói mapa de variáveis para fórmulas de bônus.
     * Chave = abreviação do atributo, valor = total do atributo.
     */
    public Map<String, Integer> buildVariaveisAtributos(List<FichaAtributo> atributos) {
        Map<String, Integer> variaveis = new HashMap<>();
        for (FichaAtributo atributo : atributos) {
            if (atributo.getAtributoConfig() != null) {
                String abreviacao = atributo.getAtributoConfig().getAbreviacao();
                if (abreviacao != null && !abreviacao.isBlank()) {
                    variaveis.put(abreviacao, atributo.getTotal() != null ? atributo.getTotal() : 0);
                }
            }
        }
        return variaveis;
    }

    /**
     * Calcula o valor base de um bônus usando a fórmula do BonusConfig.
     * Se fórmula nula ou em branco, retorna 0.
     */
    public int calcularBaseBonus(FichaBonus fichaBonus, BonusConfig config, Map<String, Integer> variaveis) {
        String formula = config.getFormulaBase();
        if (formula == null || formula.isBlank()) {
            fichaBonus.setBase(0);
            return 0;
        }
        try {
            double resultado = formulaEvaluatorService.calcularDerivado(formula, variaveis);
            int base = (int) Math.round(resultado);
            fichaBonus.setBase(base);
            return base;
        } catch (Exception e) {
            Medidas.falhaDeCalculo(Medidas.Calculo.BONUS);
            log.warn("Erro ao calcular base de bônus {}: {}", config.getNome(), e.getMessage());
            fichaBonus.setBase(0);
            return 0;
        }
    }

    /**
     * Recalcula o total de um bônus: base + vantagens + classe + itens + gloria + outros.
     */
    public int calcularTotalBonus(FichaBonus fichaBonus) {
        fichaBonus.recalcularTotal();
        return fichaBonus.getTotal();
    }

    /**
     * Recalcula todos os bônus usando os atributos como variáveis para fórmulas.
     */
    public void recalcularBonus(Ficha ficha, List<FichaAtributo> atributos, List<FichaBonus> bonus) {
        Map<String, Integer> variaveis = buildVariaveisAtributos(atributos);
        variaveis.put("nivel", ficha.getNivel() != null ? ficha.getNivel() : 1);
        for (FichaBonus fichaBonus : bonus) {
            if (fichaBonus.getBonusConfig() != null) {
                calcularBaseBonus(fichaBonus, fichaBonus.getBonusConfig(), variaveis);
            }
            calcularTotalBonus(fichaBonus);
        }
    }

    // ==================== VIDA / ESSÊNCIA / AMEAÇA ====================

    /**
     * Vida atual depois de um PUT /vida: presente é o valor final; ausente, a diferença do dano
     * dos membros sai da mostrada, ou volta para a gravada.
     */
    public static int vidaAtualAposGravar(int total, int teto, int gravada, Integer informada, int danoNovo) {
        if (informada != null) {
            return atualAposGravar(total, teto, gravada, informada);
        }
        int de = danoNovo > 0 ? Math.min(gravada, total) : gravada;
        return atualAposGravar(total, teto, gravada, de - danoNovo);
    }

    /** Efeito de um golpe (negativo) ou cura (positivo) numa parte: o que mudou nela, o dano a gravar e o que vai para a vida. */
    public record GolpeNoMembro(int membro, int danoNovo, int naVida) {}

    public static GolpeNoMembro golpeNoMembro(int vida, int dano, int valor, boolean excedenteContinua) {
        int cheia = Math.max(0, vida);
        int efetivo = Math.min(Math.max(0, dano), cheia); // golpes antigos passavam da vida da parte
        if (valor < 0) {
            int entra = Math.min(-valor, cheia - efetivo);
            return new GolpeNoMembro(-entra, dano + entra, excedenteContinua ? valor : -entra);
        }
        int volta = Math.min(valor, efetivo);
        return new GolpeNoMembro(volta, volta == 0 ? dano : efetivo - volta, volta);
    }

    /**
     * Vida ou essência a guardar quando se pede um valor. Com penalidade temporária o teto passa do
     * total, e a tela só mostra até o total: pedir o total ou mais nunca diminui o que está guardado.
     * Abaixo do total o pedido é o valor final.
     */
    public static int atualAposGravar(int total, int teto, int gravado, int pedido) {
        return pedido < total ? Math.max(0, pedido) : Math.max(gravado, Math.min(pedido, Math.max(total, teto)));
    }

    /**
     * Calcula a vida total da ficha.
     * Formula: vigorTotal + ficha.nivel + vida.vt + ficha.renascimentos + vida.outros
     *
     * <p>Nota: vida.vt representa pontos de vida adicionais por vantagens/raça/etc.
     * O vigor total do atributo é somado diretamente.</p>
     */
    public int calcularVidaTotal(Ficha ficha, FichaVida vida, int vigorTotal) {
        return calcularVidaTotal(ficha, vida, vigorTotal, 0);
    }

    /** Soma das parcelas da vida, antes do corte em zero. */
    static int vidaBruta(Ficha ficha, FichaVida vida, int vigorTotal) {
        return vigorTotal + (ficha.getNivel() != null ? ficha.getNivel() : 1) + zeroSeNulo(ficha.getRenascimentos())
                + zeroSeNulo(ficha.getAscensoes()) + zeroSeNulo(vida.getVt()) + zeroSeNulo(vida.getItens()) + zeroSeNulo(vida.getOutros())
                + zeroSeNulo(vida.getAjuste());
    }

    /** Soma das parcelas da essência, antes do corte em zero. */
    static int essenciaBruta(Ficha ficha, FichaEssencia essencia, int vigorTotal, int sabedoriaTotal) {
        return (int) Math.floor((vigorTotal + sabedoriaTotal) / 2.0)
                + (ficha.getNivel() != null ? ficha.getNivel() : 1) + zeroSeNulo(ficha.getRenascimentos())
                + zeroSeNulo(ficha.getAscensoes()) + zeroSeNulo(essencia.getVantagens()) + zeroSeNulo(essencia.getItens())
                + zeroSeNulo(essencia.getOutros()) + zeroSeNulo(essencia.getAjuste());
    }

    private int calcularVidaTotal(Ficha ficha, FichaVida vida, int vigorTotal, int semPenalidade) {
        int bruto = vidaBruta(ficha, vida, vigorTotal);
        int vidaTotal = Math.max(0, bruto);
        // Penalidade temporária não tira vida atual: o teto é o total sem ela
        int teto = Math.max(vidaTotal, semPenalidade);
        Atual atual = ajustarAtual(ficha, vida.getVidaAtual(), vida.tetoOuTotal(), teto, vida.getDevidoNivel());
        vida.setVidaAtual(atual.valor());
        vida.setDevidoNivel(atual.devido());
        vida.setVidaTotal(vidaTotal);
        vida.setTeto(teto);

        return vidaTotal;
    }

    /**
     * Calcula a vida de um membro do corpo: floor(vidaTotal * porcentagem) + bonusVantagens.
     * O campo bonusVantagens é populado por BONUS_VIDA_MEMBRO antes deste método ser chamado.
     */
    public int calcularVidaMembro(FichaVidaMembro membro, int vidaTotal, BigDecimal porcentagem) {
        if (porcentagem == null) {
            membro.setVida(0);
            return 0;
        }
        BigDecimal resultado = BigDecimal.valueOf(vidaTotal).multiply(porcentagem)
                .setScale(0, RoundingMode.FLOOR);
        int vidaProporcional = resultado.intValue();
        int bonusVantagens = membro.getBonusVantagens() != null ? membro.getBonusVantagens() : 0;
        int vida = Math.max(0, vidaProporcional + bonusVantagens);
        membro.setVida(vida);
        return vida;
    }

    /**
     * Calcula a essência total da ficha.
     * Formula: floor((vigorTotal + sabedoriaTotal) / 2) + ficha.nivel + ficha.renascimentos + essencia.vantagens + essencia.outros
     */
    public int calcularEssenciaTotal(Ficha ficha, FichaEssencia essencia, int vigorTotal, int sabedoriaTotal) {
        return calcularEssenciaTotal(ficha, essencia, vigorTotal, sabedoriaTotal, 0);
    }

    private int calcularEssenciaTotal(Ficha ficha, FichaEssencia essencia, int vigorTotal, int sabedoriaTotal,
                                      int semPenalidade) {
        int bruto = essenciaBruta(ficha, essencia, vigorTotal, sabedoriaTotal);
        int total = Math.max(0, bruto);
        int teto = Math.max(total, semPenalidade);
        Atual atual = ajustarAtual(ficha, essencia.getEssenciaAtual(), essencia.tetoOuTotal(), teto,
                essencia.getDevidoNivel());
        essencia.setEssenciaAtual(atual.valor());
        essencia.setDevidoNivel(atual.devido());
        essencia.setTotal(total);
        essencia.setTeto(teto);

        return total;
    }

    /**
     * Valor atual de vida ou essência depois que o total é recalculado.
     * Só {@code null} é "não inicializado": zero é um personagem sem nada sobrando.
     * O teto é o total sem as penalidades temporárias. Em rascunho o atual acompanha o teto,
     * mantendo o que já foi perdido: a perda que não cabe no teto fica em {@code devido} enquanto
     * o atual é zero. Fora do rascunho atual e devido ficam como estão, o atual sem passar do teto.
     * A leitura é que mostra o corte.
     */
    private Atual ajustarAtual(Ficha ficha, Integer atual, int tetoAnterior, int teto, Integer devido) {
        if (atual == null) {
            return new Atual(teto, devido);
        }
        if (ficha.getStatus() != FichaStatus.RASCUNHO) {
            return new Atual(Math.min(atual, teto), devido);
        }
        // Curado depois de zerar, o que ficou devendo não vale mais
        int perdido = Math.max(0, tetoAnterior - atual) + (atual == 0 ? zeroSeNulo(devido) : 0);
        int sobra = teto - perdido;
        return new Atual(Math.max(0, sobra), sobra < 0 ? Integer.valueOf(-sobra) : null);
    }

    private record Atual(int valor, Integer devido) {
    }

    /**
     * Calcula o total de ameaça da ficha.
     * Formula: ficha.nivel + ameaca.itens + ameaca.titulos + ameaca.renascimentos + ameaca.outros
     */
    public int calcularAmeacaTotal(Ficha ficha, FichaAmeaca ameaca) {
        int nivelFicha = ficha.getNivel() != null ? ficha.getNivel() : 1;
        int itens = ameaca.getItens() != null ? ameaca.getItens() : 0;
        int titulos = ameaca.getTitulos() != null ? ameaca.getTitulos() : 0;
        int renascimentos = ameaca.getRenascimentos() != null ? ameaca.getRenascimentos() : 0;
        int outros = ameaca.getOutros() != null ? ameaca.getOutros() : 0;

        int ajuste = ameaca.getAjuste() != null ? ameaca.getAjuste() : 0;
        int total = Math.max(0, nivelFicha + itens + titulos + renascimentos + outros + ajuste + ameaca.getItensNegativos());
        ameaca.setTotal(total);
        return total;
    }

    /**
     * Recalcula vida, vida por membro, essência e ameaça em sequência.
     */
    public void recalcularEstado(
            Ficha ficha,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia,
            FichaAmeaca ameaca,
            int vigorTotal,
            int sabedoriaTotal) {

        recalcularEstado(ficha, vida, membros, essencia, ameaca, vigorTotal, sabedoriaTotal, 0, 0);
    }

    private void recalcularEstado(Ficha ficha, FichaVida vida, List<FichaVidaMembro> membros,
                                  FichaEssencia essencia, FichaAmeaca ameaca, int vigorTotal,
                                  int sabedoriaTotal, int vidaSemPenalidade, int essenciaSemPenalidade) {

        // 1. Vida total
        int vidaTotal = calcularVidaTotal(ficha, vida, vigorTotal, vidaSemPenalidade);

        // 2. Vida por membro
        for (FichaVidaMembro membro : membros) {
            BigDecimal porcentagem = membro.getMembroCorpoConfig() != null
                    ? membro.getMembroCorpoConfig().getPorcentagemVida()
                    : null;
            calcularVidaMembro(membro, vidaTotal, porcentagem);
        }

        // 3. Essência
        calcularEssenciaTotal(ficha, essencia, vigorTotal, sabedoriaTotal, essenciaSemPenalidade);

        // 4. Ameaça: cada renascimento e cada ascensão soma 1
        ameaca.setRenascimentos(zeroSeNulo(ficha.getRenascimentos()) + zeroSeNulo(ficha.getAscensoes()));
        calcularAmeacaTotal(ficha, ameaca);
    }

    // ==================== RECALCULAR TUDO ====================

    /**
     * Recalcula todos os valores derivados da ficha.
     *
     * <p>Sequência completa:</p>
     * <ol>
     *   <li>Reset de campos deriváveis (idempotência)</li>
     *   <li>Bônus raciais (GAP-CALC-03)</li>
     *   <li>Bônus de classe em bônus derivados (GAP-CALC-01)</li>
     *   <li>Bônus de classe em aptidões (GAP-CALC-02)</li>
     *   <li>Atributos → bônus → vida/essência/ameaça</li>
     *   <li>DADO_UP nas prospecções</li>
     * </ol>
     *
     * @param ficha              ficha com raca e classe carregados (para logging)
     * @param atributos          lista de FichaAtributo com AtributoConfig carregado
     * @param aptidoes           lista de FichaAptidao com AptidaoConfig carregado
     * @param bonus              lista de FichaBonus com BonusConfig carregado
     * @param vida               FichaVida da ficha
     * @param membros            lista de FichaVidaMembro com MembroCorpoConfig carregado
     * @param essencia           FichaEssencia da ficha
     * @param ameaca             FichaAmeaca da ficha
     * @param racaBonusAtributos lista de RacaBonusAtributo da raça (carregados via JOIN FETCH)
     * @param classeBonus        lista de ClasseBonus da classe (carregados previamente via JOIN FETCH)
     * @param classeAptidaoBonus lista de ClasseAptidaoBonus da classe (carregados previamente)
     * @param vantagens          lista de FichaVantagem com VantagemConfig.efeitos carregados via JOIN FETCH
     * @param dadosOrdenados     lista de DadoProspeccaoConfig do jogo ordenada por ordemExibicao ASC
     * @param prospeccoes        lista de FichaProspeccao da ficha (para aplicar DADO_UP)
     * @return de onde veio cada número calculado, só em memória
     */
    public OrigensCalculo recalcular(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia,
            FichaAmeaca ameaca,
            List<RacaBonusAtributo> racaBonusAtributos,
            List<ClasseBonus> classeBonus,
            List<ClasseAptidaoBonus> classeAptidaoBonus,
            List<FichaVantagem> vantagens,
            List<DadoProspeccaoConfig> dadosOrdenados,
            List<FichaProspeccao> prospeccoes,
            List<FichaItem> itensEquipados) {

        return recalcular(ficha, atributos, aptidoes, bonus, vida, membros, essencia, ameaca,
                racaBonusAtributos, classeBonus, classeAptidaoBonus, vantagens,
                dadosOrdenados, prospeccoes, itensEquipados, PartesDoJogo.TUDO);
    }

    /** O mesmo cálculo, respeitando o que o Mestre desligou no jogo da ficha. */
    public OrigensCalculo recalcular(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia,
            FichaAmeaca ameaca,
            List<RacaBonusAtributo> racaBonusAtributos,
            List<ClasseBonus> classeBonus,
            List<ClasseAptidaoBonus> classeAptidaoBonus,
            List<FichaVantagem> vantagens,
            List<DadoProspeccaoConfig> dadosOrdenados,
            List<FichaProspeccao> prospeccoes,
            List<FichaItem> itensEquipados,
            PartesDoJogo partes) {

        return recalcular(ficha, atributos, aptidoes, bonus, vida, membros, essencia, ameaca,
                racaBonusAtributos, classeBonus, classeAptidaoBonus, vantagens,
                dadosOrdenados, prospeccoes, itensEquipados, partes, List.of(), semPenalidade -> List.of());
    }

    /** O mesmo cálculo, somando os efeitos temporários (ajuste do Mestre, condição). */
    public OrigensCalculo recalcular(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia,
            FichaAmeaca ameaca,
            List<RacaBonusAtributo> racaBonusAtributos,
            List<ClasseBonus> classeBonus,
            List<ClasseAptidaoBonus> classeAptidaoBonus,
            List<FichaVantagem> vantagens,
            List<DadoProspeccaoConfig> dadosOrdenados,
            List<FichaProspeccao> prospeccoes,
            List<FichaItem> itensEquipados,
            PartesDoJogo partes,
            List<EfeitoTemporario> efeitos,
            /* Efeitos que dependem dos atributos já totalizados (excesso de peso) */
            Function<List<FichaAtributo>, List<EfeitoTemporario>> peloTotal) {

        // Primeira passagem sem as penalidades temporárias, só para saber até onde o atual pode ir:
        // elas chegam à vida e à essência também por fórmulas, que não dá para desfazer somando
        aplicarParcelas(ficha, atributos, aptidoes, bonus, vida, membros, essencia, ameaca,
                racaBonusAtributos, classeBonus, classeAptidaoBonus, vantagens, dadosOrdenados,
                prospeccoes, itensEquipados, partes,
                efeitos.stream().filter(e -> e.valor() >= 0).toList(), semPenalidade -> List.of());
        PapeisDeAtributo papeis = partes.papeis();
        int vidaSemPenalidade = vidaBruta(ficha, vida, papeis.total(Papel.VIDA, atributos));
        int essenciaSemPenalidade = essenciaBruta(ficha, essencia,
                papeis.total(Papel.VIDA, atributos), papeis.total(Papel.ESSENCIA, atributos));

        // Segunda passagem: os números que valem
        OrigensCalculo origens = aplicarParcelas(ficha, atributos, aptidoes, bonus, vida, membros,
                essencia, ameaca, racaBonusAtributos, classeBonus, classeAptidaoBonus, vantagens,
                dadosOrdenados, prospeccoes, itensEquipados, partes, efeitos, peloTotal);

        // PASSO 7: recalcular totais de aptidões (total = base + sorte + classe + outros + ajuste)
        aptidoes.forEach(FichaAptidao::recalcularTotal);

        // PASSO 8: recalcular bônus derivados (base via fórmula + demais parcelas)
        recalcularBonus(ficha, atributos, bonus);

        // PASSO 10: atributos de vida e de essência (escolha do Mestre ou sigla)
        int vigorTotal = papeis.total(Papel.VIDA, atributos);
        int sabedoriaTotal = papeis.total(Papel.ESSENCIA, atributos);

        // PASSO 11: recalcular estado (vida, membros, essência, ameaça)
        recalcularEstado(ficha, vida, membros, essencia, ameaca, vigorTotal, sabedoriaTotal,
                vidaSemPenalidade, essenciaSemPenalidade);

        registrarParcelasDaFicha(origens, ficha, atributos, aptidoes, bonus, vida, essencia,
                vigorTotal, sabedoriaTotal, papeis);
        registrarParcelasDaAmeaca(origens, ficha, ameaca);

        return origens;
    }

    /** Passos 0 a 6: tudo o que entra nas parcelas e nos totais de atributos, antes dos derivados. */
    private OrigensCalculo aplicarParcelas(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia,
            FichaAmeaca ameaca,
            List<RacaBonusAtributo> racaBonusAtributos,
            List<ClasseBonus> classeBonus,
            List<ClasseAptidaoBonus> classeAptidaoBonus,
            List<FichaVantagem> vantagens,
            List<DadoProspeccaoConfig> dadosOrdenados,
            List<FichaProspeccao> prospeccoes,
            List<FichaItem> itensEquipados,
            PartesDoJogo partes,
            List<EfeitoTemporario> efeitos,
            Function<List<FichaAtributo>, List<EfeitoTemporario>> peloTotal) {

        OrigensCalculo origens = new OrigensCalculo();

        // PASSO 0: aplicar efeitos de vantagens (antes dos demais cálculos)
        // zerarContribuicoesVantagens é sempre chamado (dentro de aplicarEfeitosVantagens)
        // para garantir idempotência mesmo quando não há vantagens.
        List<FormulaDaFicha> formulas = aplicarEfeitosVantagens(
                vantagens != null ? vantagens : List.of(),
                atributos, aptidoes, bonus, vida, membros, essencia,
                dadosOrdenados != null ? dadosOrdenados : List.of(),
                prospeccoes != null ? prospeccoes : List.of(),
                origens);

        // PASSO 1: zerar campos de raça/classe que serão recalculados nos passos 2–4
        resetarCamposDerivaveis(bonus);

        // PASSO 2: aplicar bônus raciais em FichaAtributo.outros (GAP-CALC-03)
        aplicarRacaBonusAtributo(ficha, atributos, racaBonusAtributos, origens);

        // PASSO 3: aplicar bônus de classe em FichaBonus.classe (GAP-CALC-01)
        aplicarClasseBonus(ficha, bonus, classeBonus, origens);

        // PASSO 4: aplicar bônus de classe em FichaAptidao.classe (GAP-CALC-02)
        aplicarClasseAptidaoBonus(ficha, aptidoes, classeAptidaoBonus);

        // PASSO 5: zerar contribuições de itens e reaplicar efeitos dos itens equipados
        zerarContribuicoesItens(bonus, vida, essencia, ameaca);
        formulas.addAll(aplicarEfeitosItens(ficha,
                itensEquipados != null ? itensEquipados : List.of(),
                atributos, aptidoes, bonus, vida, essencia, ameaca, origens,
                partes.ligada(ParteDoJogo.DURABILIDADE)));

        // Efeitos temporários: depois de tudo o que é permanente, antes dos totais
        zerarAjustes(atributos, aptidoes, bonus, vida, essencia, ameaca);
        aplicarEfeitosTemporarios(efeitos, atributos, aptidoes, bonus, vida, essencia, ameaca, origens);
        recalcularAtributos(atributos);

        // Fórmulas (vantagem e item) que somam em atributo: antes do excesso de peso, que mede a Força com elas
        aplicarFormulasDeAtributo(ficha, formulas, atributos, origens);
        recalcularAtributos(atributos);

        List<EfeitoTemporario> porExcesso = peloTotal.apply(atributos);
        aplicarEfeitosTemporarios(porExcesso, atributos, aptidoes, bonus, vida, essencia, ameaca, origens);

        // PASSO 6: recalcular totais de atributos (total = base + nivel + outros)
        recalcularAtributos(atributos);

        aplicarDemaisFormulas(ficha, formulas, atributos, aptidoes, bonus, vida, essencia, origens);

        return origens;
    }

    /** Parcelas que já são campos da ficha; raça, classe, vantagem e item entram onde são aplicadas. */
    private void registrarParcelasDaFicha(
            OrigensCalculo origens,
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            FichaEssencia essencia,
            int vigorTotal,
            int sabedoriaTotal,
            PapeisDeAtributo papeis) {

        for (FichaAtributo atributo : atributos) {
            origens.adicionar(atributo, TipoOrigem.PONTOS, "Pontos", atributo.getBase());
            origens.adicionar(atributo, TipoOrigem.NIVEL, "Nível", atributo.getNivel());
            origens.adicionar(atributo, TipoOrigem.OUTROS, "Outros", atributo.getOutrosGuardados());
        }

        for (FichaAptidao aptidao : aptidoes) {
            origens.adicionar(aptidao, TipoOrigem.PONTOS, "Pontos", aptidao.getBase());
            origens.adicionar(aptidao, TipoOrigem.OUTROS, "Sorte", aptidao.getSorte());
            if (ficha.getClasse() != null) {
                origens.adicionar(aptidao, TipoOrigem.CLASSE, ficha.getClasse().getNome(), aptidao.getClasse());
            } else {
                origens.adicionar(aptidao, TipoOrigem.OUTROS, "Classe", aptidao.getClasse());
            }
        }

        int nivelFicha = ficha.getNivel() != null ? ficha.getNivel() : 1;
        Map<String, Integer> variaveis = buildVariaveisAtributos(atributos);
        variaveis.put("nivel", nivelFicha);
        for (FichaBonus fichaBonus : bonus) {
            if (fichaBonus.getBonusConfig() != null) {
                String formula = fichaBonus.getBonusConfig().getFormulaBase();
                origens.adicionar(fichaBonus, parcelaDeFormula("Fórmula", fichaBonus.getBase(), formula,
                        usadasNaFormula(formula, variaveis)));
            }
            origens.adicionar(fichaBonus, TipoOrigem.GLORIA, "Glória", fichaBonus.getGloria());
            origens.adicionar(fichaBonus, TipoOrigem.OUTROS, "Outros", fichaBonus.getOutros());
        }

        String vigor = papeis.nome(Papel.VIDA, atributos);
        String siglaVida = papeis.sigla(Papel.VIDA, atributos);
        origens.adicionar(vida, parcelaDeFormula(vigor, vigorTotal, siglaVida, Map.of(siglaVida, vigorTotal)));
        origens.adicionar(vida, TipoOrigem.NIVEL, "Nível", nivelFicha);
        origens.adicionar(vida, TipoOrigem.OUTROS, "Renascimentos", ficha.getRenascimentos());
        origens.adicionar(vida, TipoOrigem.OUTROS, "Ascensões", ficha.getAscensoes());
        origens.adicionar(vida, TipoOrigem.OUTROS, "Outros", vida.getOutros());
        registrarMinimoZero(origens, vida, vidaBruta(ficha, vida, vigorTotal));

        String sabedoria = papeis.nome(Papel.ESSENCIA, atributos);
        String siglaEssencia = papeis.sigla(Papel.ESSENCIA, atributos);
        // Os dois papéis podem ser o mesmo atributo: Map.of recusaria a chave repetida
        Map<String, Integer> daEssencia = new LinkedHashMap<>();
        daEssencia.put(siglaVida, vigorTotal);
        daEssencia.put(siglaEssencia, sabedoriaTotal);
        origens.adicionar(essencia, parcelaDeFormula("(" + vigor + " + " + sabedoria + ") / 2",
                (int) Math.floor((vigorTotal + sabedoriaTotal) / 2.0),
                "(" + siglaVida + " + " + siglaEssencia + ") / 2", daEssencia));
        origens.adicionar(essencia, TipoOrigem.NIVEL, "Nível", nivelFicha);
        origens.adicionar(essencia, TipoOrigem.OUTROS, "Renascimentos", ficha.getRenascimentos());
        origens.adicionar(essencia, TipoOrigem.OUTROS, "Ascensões", ficha.getAscensoes());
        origens.adicionar(essencia, TipoOrigem.OUTROS, "Outros", essencia.getOutros());
        registrarMinimoZero(origens, essencia, essenciaBruta(ficha, essencia, vigorTotal, sabedoriaTotal));
    }

    private void registrarParcelasDaAmeaca(OrigensCalculo origens, Ficha ficha, FichaAmeaca ameaca) {
        int nivelFicha = ficha.getNivel() != null ? ficha.getNivel() : 1;
        origens.adicionar(ameaca, TipoOrigem.NIVEL, "Nível", nivelFicha);
        origens.adicionar(ameaca, TipoOrigem.OUTROS, "Títulos", ameaca.getTitulos());
        origens.adicionar(ameaca, TipoOrigem.OUTROS, "Renascimentos", ficha.getRenascimentos());
        origens.adicionar(ameaca, TipoOrigem.OUTROS, "Ascensões", ficha.getAscensoes());
        origens.adicionar(ameaca, TipoOrigem.OUTROS, "Outros", ameaca.getOutros());
        registrarMinimoZero(origens, ameaca, nivelFicha + zeroSeNulo(ameaca.getItens())
                + zeroSeNulo(ameaca.getTitulos()) + zeroSeNulo(ameaca.getRenascimentos())
                + zeroSeNulo(ameaca.getOutros()) + zeroSeNulo(ameaca.getAjuste()) + ameaca.getItensNegativos());
    }

    /** Quando o piso zero agiu, a parcela que falta para a soma fechar. */
    private void registrarMinimoZero(OrigensCalculo origens, Object alvo, int bruto) {
        origens.adicionar(alvo, TipoOrigem.OUTROS, "Mínimo zero", Math.max(0, -bruto));
    }

    private static int zeroSeNulo(Integer valor) {
        return valor != null ? valor : 0;
    }

    private static void zerarAjustes(List<FichaAtributo> atributos,
                                     List<FichaAptidao> aptidoes,
                                     List<FichaBonus> bonus,
                                     FichaVida vida,
                                     FichaEssencia essencia,
                                     FichaAmeaca ameaca) {
        atributos.forEach(a -> a.setAjuste(0));
        aptidoes.forEach(a -> a.setAjuste(0));
        bonus.forEach(b -> b.setAjuste(0));
        vida.setAjuste(0);
        essencia.setAjuste(0);
        ameaca.setAjuste(0);
    }

    private void aplicarEfeitosTemporarios(List<EfeitoTemporario> efeitos,
                                           List<FichaAtributo> atributos,
                                           List<FichaAptidao> aptidoes,
                                           List<FichaBonus> bonus,
                                           FichaVida vida,
                                           FichaEssencia essencia,
                                           FichaAmeaca ameaca,
                                           OrigensCalculo origens) {
        for (EfeitoTemporario efeito : efeitos) {
            Object alvo = switch (efeito.alvo()) {
                case ATRIBUTO -> atributos.stream()
                        .filter(a -> a.getAtributoConfig() != null
                                && a.getAtributoConfig().getId().equals(efeito.alvoConfigId()))
                        .findFirst().orElse(null);
                case APTIDAO -> aptidoes.stream()
                        .filter(a -> a.getAptidaoConfig() != null
                                && a.getAptidaoConfig().getId().equals(efeito.alvoConfigId()))
                        .findFirst().orElse(null);
                case BONUS -> bonus.stream()
                        .filter(b -> b.getBonusConfig() != null
                                && b.getBonusConfig().getId().equals(efeito.alvoConfigId()))
                        .findFirst().orElse(null);
                case VIDA -> vida;
                case ESSENCIA -> essencia;
                case AMEACA -> ameaca;
            };
            // Alvo que a ficha não tem (configuração excluída) é ignorado
            if (alvo == null) {
                continue;
            }
            int valor = efeito.valor();
            if (alvo instanceof FichaAtributo a) {
                a.setAjuste(a.getAjuste() + valor);
            } else if (alvo instanceof FichaAptidao a) {
                a.setAjuste(a.getAjuste() + valor);
            } else if (alvo instanceof FichaBonus b) {
                b.setAjuste(b.getAjuste() + valor);
            } else if (alvo instanceof FichaVida v) {
                v.setAjuste(v.getAjuste() + valor);
            } else if (alvo instanceof FichaEssencia e) {
                e.setAjuste(e.getAjuste() + valor);
            } else if (alvo instanceof FichaAmeaca am) {
                am.setAjuste(am.getAjuste() + valor);
            }
            origens.adicionar(alvo, efeito.origem(), efeito.nome(), valor);
        }
    }

    private OrigemValorResponse parcelaDeFormula(String nome, Integer valor, String formula,
                                                 Map<String, Integer> atributos) {
        return new OrigemValorResponse(TipoOrigem.FORMULA, nome, valor != null ? valor : 0,
                false, formula, atributos);
    }

    private Map<String, Integer> usadasNaFormula(String formula, Map<String, Integer> variaveis) {
        Map<String, Integer> usadas = new LinkedHashMap<>();
        if (formula != null) {
            variaveis.forEach((sigla, total) -> {
                // Aceita minúscula e número colado ("2vig"), que também calculam
                if (Pattern.compile("(?<![\\p{L}_])" + Pattern.quote(sigla) + "(?![\\p{L}0-9_])",
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(formula).find()) {
                    usadas.put(sigla, total);
                }
            });
        }
        return usadas;
    }

    // ==================== PROSPECÇÃO ====================

    /**
     * Calcula o dado disponível resultante de todas as vantagens DADO_UP ativas.
     * Retorna o DadoProspeccaoConfig correspondente à maior posição alcançada,
     * ou null se não há vantagem DADO_UP ativa.
     *
     * <p>Lógica: cada nível de DADO_UP avança uma posição na sequência (0-indexed).
     * Múltiplas vantagens DADO_UP: vence a maior posição (MAX, não acumulam).
     * Cap no último dado se o nível excede o tamanho da sequência.</p>
     *
     * @param vantagens      vantagens da ficha com efeitos carregados
     * @param dadosOrdenados lista de DadoProspeccaoConfig ordenada por ordemExibicao ASC
     */
    public DadoProspeccaoConfig calcularDadoUp(
            List<FichaVantagem> vantagens,
            List<DadoProspeccaoConfig> dadosOrdenados) {

        if (dadosOrdenados == null || dadosOrdenados.isEmpty()) return null;

        int posicaoMaxima = -1;

        for (FichaVantagem fichaVantagem : vantagens) {
            if (fichaVantagem.getVantagemConfig() == null) continue;
            int nivel = fichaVantagem.getNivelAtual() != null ? fichaVantagem.getNivelAtual() : 1;

            for (VantagemEfeito efeito : fichaVantagem.getVantagemConfig().getEfeitos()) {
                if (efeito.getDeletedAt() != null) continue;
                if (efeito.getTipoEfeito() != TipoEfeito.DADO_UP) continue;

                int posicaoCandidata = nivel - 1; // 0-indexed: nível 1 → posição 0
                if (posicaoCandidata > posicaoMaxima) {
                    posicaoMaxima = posicaoCandidata;
                }
            }
        }

        if (posicaoMaxima < 0) return null;

        int indiceFinal = Math.min(posicaoMaxima, dadosOrdenados.size() - 1);
        return dadosOrdenados.get(indiceFinal);
    }

    // ==================== MÉTODOS PRIVADOS ====================

    /**
     * Passo 1 da sequência: zera campos de raça/classe que serão recalculados nos passos 2–4.
     * Chamado após zerarContribuicoesVantagens para garantir idempotência completa.
     * NÃO zera campos de entrada manual do Mestre (itens, gloria, outros, etc.).
     *
     * <p>Campos gerenciados pelo PASSO 0 (zerarContribuicoesVantagens):
     * atributo.outros, aptidao.outros, bonus.vantagens, vida.vt,
     * membro.bonusVantagens e essencia.vantagens.</p>
     */
    private void resetarCamposDerivaveis(List<FichaBonus> bonus) {
        bonus.forEach(b -> b.setClasse(0));
        // FichaAptidao.classe NÃO é resetado aqui porque pode ser definido manualmente pelo Mestre.
        // O aplicarClasseAptidaoBonus sobrescreve o valor quando há ClasseAptidaoBonus configurado.
    }

    /**
     * Passo 2 da sequência: aplica bônus raciais em FichaAtributo.outros.
     * Bônus de raça é fixo (não escala com nível) e pode ser negativo.
     * O campo outros já foi zerado no Passo 1 — este método soma em cima de zero.
     *
     * @param ficha              ficha (usada apenas para logging)
     * @param atributos          lista de FichaAtributo da ficha
     * @param racaBonusAtributos lista de RacaBonusAtributo carregados com JOIN FETCH pelo FichaService
     */
    private void aplicarRacaBonusAtributo(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<RacaBonusAtributo> racaBonusAtributos,
            OrigensCalculo origens) {

        if (racaBonusAtributos == null || racaBonusAtributos.isEmpty()) return;

        Map<Long, FichaAtributo> atributosMap = atributos.stream()
                .filter(a -> a.getAtributoConfig() != null)
                .collect(Collectors.toMap(a -> a.getAtributoConfig().getId(), a -> a));

        String nomeRaca = ficha.getRaca() != null ? ficha.getRaca().getNome() : "desconhecida";
        for (RacaBonusAtributo racaBonus : racaBonusAtributos) {
            if (racaBonus.getAtributo() == null) continue;
            FichaAtributo alvo = atributosMap.get(racaBonus.getAtributo().getId());
            if (alvo != null) {
                alvo.setOutros(alvo.getOutros() + racaBonus.getBonus());
                origens.adicionar(alvo, TipoOrigem.RACA, nomeRaca, racaBonus.getBonus());
            } else {
                log.warn("RacaBonusAtributo: FichaAtributo não encontrado para AtributoConfig ID {} (raça: {})",
                        racaBonus.getAtributo().getId(), nomeRaca);
            }
        }
    }

    /**
     * Passo 3 da sequência: aplica bônus de classe em FichaBonus.classe.
     * Fórmula: round(classeBonus.valorPorNivel * ficha.nivel) para cada BonusConfig da classe.
     * O campo classe já foi zerado no Passo 1 — este método sobrescreve com o valor correto.
     * ClasseBonus é opcional: classes sem bônus configurados retornam lista vazia.
     *
     * @param ficha       ficha com getClasse() carregado
     * @param bonus       lista de FichaBonus da ficha
     * @param classeBonus lista de ClasseBonus da classe (carregados pelo FichaService via JOIN FETCH)
     */
    private void aplicarClasseBonus(Ficha ficha, List<FichaBonus> bonus, List<ClasseBonus> classeBonus,
                                    OrigensCalculo origens) {
        if (ficha.getClasse() == null || classeBonus.isEmpty()) return;

        int nivel = ficha.getNivel() != null ? ficha.getNivel() : 1;

        Map<Long, FichaBonus> bonusMap = bonus.stream()
                .filter(b -> b.getBonusConfig() != null)
                .collect(Collectors.toMap(b -> b.getBonusConfig().getId(), b -> b));

        for (ClasseBonus cb : classeBonus) {
            if (cb.getBonus() == null) continue;
            FichaBonus alvo = bonusMap.get(cb.getBonus().getId());
            if (alvo != null) {
                int valorClasse = cb.getValorPorNivel() != null
                        ? cb.getValorPorNivel().multiply(BigDecimal.valueOf(nivel))
                                .setScale(0, RoundingMode.HALF_UP).intValue()
                        : 0;
                alvo.setClasse(alvo.getClasse() + valorClasse);
                origens.adicionar(alvo, TipoOrigem.CLASSE, ficha.getClasse().getNome(), valorClasse);
            } else {
                log.warn("ClasseBonus: FichaBonus não encontrado para BonusConfig ID {} (classe: {})",
                        cb.getBonus().getId(), ficha.getClasse().getNome());
            }
        }
    }

    /**
     * Passo 4 da sequência: aplica bônus fixo de classe em FichaAptidao.classe.
     * ClasseAptidaoBonus.bonus é FIXO — não multiplica pelo nível.
     * O campo classe já foi zerado no Passo 1 — este método soma sobre zero.
     * ClasseAptidaoBonus é opcional: classes sem bônus de aptidão retornam lista vazia.
     *
     * @param ficha              ficha com getClasse() carregado
     * @param aptidoes           lista de FichaAptidao da ficha
     * @param classeAptidaoBonus lista de ClasseAptidaoBonus (carregados pelo FichaService)
     */
    private void aplicarClasseAptidaoBonus(
            Ficha ficha,
            List<FichaAptidao> aptidoes,
            List<ClasseAptidaoBonus> classeAptidaoBonus) {

        if (ficha.getClasse() == null || classeAptidaoBonus.isEmpty()) return;

        Map<Long, FichaAptidao> aptidoesMap = aptidoes.stream()
                .filter(a -> a.getAptidaoConfig() != null)
                .collect(Collectors.toMap(a -> a.getAptidaoConfig().getId(), a -> a));

        for (ClasseAptidaoBonus cab : classeAptidaoBonus) {
            if (cab.getAptidao() == null) continue;
            FichaAptidao alvo = aptidoesMap.get(cab.getAptidao().getId());
            if (alvo != null) {
                // Sobrescreve (não soma) para garantir idempotência do campo calculado.
                // Aptidões sem ClasseAptidaoBonus mantêm o valor definido manualmente pelo Mestre.
                alvo.setClasse(cab.getBonus() != null ? cab.getBonus() : 0);
            } else {
                log.warn("ClasseAptidaoBonus: FichaAptidao não encontrada para AptidaoConfig ID {} (classe: {})",
                        cab.getAptidao().getId(), ficha.getClasse().getNome());
            }
        }
    }

    /**
     * Aplica efeitos de VantagemConfig sobre os sub-registros da ficha.
     *
     * <p>Processa os tipos de {@link br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito}:
     * BONUS_ATRIBUTO, BONUS_APTIDAO, BONUS_VIDA, BONUS_ESSENCIA, BONUS_DERIVADO,
     * BONUS_VIDA_MEMBRO e DADO_UP. FORMULA_CUSTOMIZADA com fórmula e alvo é devolvida para ser
     * calculada junto das fórmulas de item; sem alvo é só descrição.</p>
     *
     * <p>Chamado no PASSO 0 de recalcular(), antes do reset das demais parcelas e antes
     * de recalcularAtributos(). A ordem é crítica: os bônus de vantagem em atributos devem
     * estar populados antes do cálculo dos totais.</p>
     *
     * @param vantagens      lista de FichaVantagem com VantagemConfig.efeitos carregados via JOIN FETCH
     * @param atributos      lista de FichaAtributo da ficha
     * @param aptidoes       lista de FichaAptidao da ficha
     * @param bonus          lista de FichaBonus da ficha
     * @param vida           FichaVida da ficha
     * @param membros        lista de FichaVidaMembro da ficha
     * @param essencia       FichaEssencia da ficha
     * @param dadosOrdenados lista de DadoProspeccaoConfig ordenada por ordemExibicao ASC
     * @param prospeccoes    lista de FichaProspeccao da ficha
     */
    private List<FormulaDaFicha> aplicarEfeitosVantagens(
            List<FichaVantagem> vantagens,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia,
            List<DadoProspeccaoConfig> dadosOrdenados,
            List<FichaProspeccao> prospeccoes,
            OrigensCalculo origens) {

        zerarContribuicoesVantagens(atributos, aptidoes, bonus, vida, membros, essencia);

        Map<Long, FichaAtributo> atributosMap = atributos.stream()
                .filter(a -> a.getAtributoConfig() != null)
                .collect(Collectors.toMap(a -> a.getAtributoConfig().getId(), a -> a));

        Map<Long, FichaAptidao> aptidoesMap = aptidoes.stream()
                .filter(a -> a.getAptidaoConfig() != null)
                .collect(Collectors.toMap(a -> a.getAptidaoConfig().getId(), a -> a));

        Map<Long, FichaBonus> bonusMap = bonus.stream()
                .filter(b -> b.getBonusConfig() != null)
                .collect(Collectors.toMap(b -> b.getBonusConfig().getId(), b -> b));

        Map<Long, FichaVidaMembro> membrosMap = membros.stream()
                .filter(m -> m.getMembroCorpoConfig() != null)
                .collect(Collectors.toMap(m -> m.getMembroCorpoConfig().getId(), m -> m));

        List<FormulaDaFicha> formulas = new ArrayList<>();

        for (FichaVantagem fichaVantagem : vantagens) {
            if (fichaVantagem.getVantagemConfig() == null) {
                log.warn("FichaVantagem ID {} sem VantagemConfig — ignorado", fichaVantagem.getId());
                continue;
            }
            int nivel = fichaVantagem.getNivelAtual() != null ? fichaVantagem.getNivelAtual() : 1;

            for (VantagemEfeito efeito : fichaVantagem.getVantagemConfig().getEfeitos()) {
                if (efeito.getDeletedAt() != null) continue; // RN-001: soft delete

                switch (efeito.getTipoEfeito()) {
                    case BONUS_ATRIBUTO -> {
                        if (efeito.getAtributoAlvo() == null) {
                            log.warn("BONUS_ATRIBUTO sem atributoAlvo — efeito ID {}", efeito.getId());
                            break;
                        }
                        FichaAtributo alvo = atributosMap.get(efeito.getAtributoAlvo().getId());
                        if (alvo != null) {
                            int valor = calcularValorEfeito(efeito, nivel);
                            alvo.setOutros(alvo.getOutros() + valor);
                            origens.adicionar(alvo, parcelaDeVantagem(fichaVantagem, valor));
                        } else {
                            log.warn("BONUS_ATRIBUTO: FichaAtributo não encontrado para AtributoConfig ID {}",
                                    efeito.getAtributoAlvo().getId());
                        }
                    }
                    case BONUS_APTIDAO -> {
                        if (efeito.getAptidaoAlvo() == null) {
                            log.warn("BONUS_APTIDAO sem aptidaoAlvo — efeito ID {}", efeito.getId());
                            break;
                        }
                        FichaAptidao alvo = aptidoesMap.get(efeito.getAptidaoAlvo().getId());
                        if (alvo != null) {
                            int valor = calcularValorEfeito(efeito, nivel);
                            alvo.setOutros(alvo.getOutros() + valor);
                            origens.adicionar(alvo, parcelaDeVantagem(fichaVantagem, valor));
                        } else {
                            log.warn("BONUS_APTIDAO: FichaAptidao não encontrada para AptidaoConfig ID {}",
                                    efeito.getAptidaoAlvo().getId());
                        }
                    }
                    case BONUS_VIDA -> {
                        int bonus2 = calcularValorEfeito(efeito, nivel);
                        vida.setVt(vida.getVt() + bonus2);
                        origens.adicionar(vida, parcelaDeVantagem(fichaVantagem, bonus2));
                    }
                    case BONUS_ESSENCIA -> {
                        int bonus2 = calcularValorEfeito(efeito, nivel);
                        essencia.setVantagens(essencia.getVantagens() + bonus2);
                        origens.adicionar(essencia, parcelaDeVantagem(fichaVantagem, bonus2));
                    }
                    case BONUS_DERIVADO -> {
                        if (efeito.getBonusAlvo() == null) {
                            log.warn("BONUS_DERIVADO sem bonusAlvo — efeito ID {}", efeito.getId());
                            break;
                        }
                        FichaBonus alvoBonus = bonusMap.get(efeito.getBonusAlvo().getId());
                        if (alvoBonus != null) {
                            int valor = calcularValorEfeito(efeito, nivel);
                            alvoBonus.setVantagens(alvoBonus.getVantagens() + valor);
                            origens.adicionar(alvoBonus, parcelaDeVantagem(fichaVantagem, valor));
                        } else {
                            log.warn("BONUS_DERIVADO: FichaBonus não encontrada para BonusConfig ID {}",
                                    efeito.getBonusAlvo().getId());
                        }
                    }
                    case BONUS_VIDA_MEMBRO -> {
                        if (efeito.getMembroAlvo() == null) {
                            log.warn("BONUS_VIDA_MEMBRO sem membroAlvo — efeito ID {}", efeito.getId());
                            break;
                        }
                        FichaVidaMembro alvoMembro = membrosMap.get(efeito.getMembroAlvo().getId());
                        if (alvoMembro != null) {
                            alvoMembro.setBonusVantagens(alvoMembro.getBonusVantagens() + calcularValorEfeito(efeito, nivel));
                        } else {
                            log.warn("BONUS_VIDA_MEMBRO: FichaVidaMembro não encontrada para MembroCorpoConfig ID {}",
                                    efeito.getMembroAlvo().getId());
                        }
                    }
                    case DADO_UP -> { /* tratado em lote após o loop — ver abaixo */ }
                    case FORMULA_CUSTOMIZADA -> {
                        if (efeito.getFormula() != null && !efeito.getFormula().isBlank()
                                && (efeito.getAtributoAlvo() != null || efeito.getBonusAlvo() != null)) {
                            formulas.add(formulaDeVantagem(fichaVantagem, efeito, nivel));
                        }
                    }
                }
            }
        }

        // Aplicar DADO_UP em lote: calcula o dado resultante uma única vez e atualiza todas as prospecções
        DadoProspeccaoConfig dadoResultante = calcularDadoUp(vantagens, dadosOrdenados);
        for (FichaProspeccao prospeccao : prospeccoes) {
            prospeccao.setDadoDisponivel(dadoResultante);
        }
        return formulas;
    }

    private FormulaDaFicha formulaDeVantagem(FichaVantagem fichaVantagem, VantagemEfeito efeito, int nivel) {
        VantagemConfig config = fichaVantagem.getVantagemConfig();
        return new FormulaDaFicha(TipoOrigem.VANTAGEM, nomeNaConta(fichaVantagem),
                config.getTipoVantagem() == TipoVantagem.INSOLITUS, efeito.getFormula(),
                Map.of("nivel_vantagem", nivel),
                efeito.getAtributoAlvo() == null ? null : efeito.getAtributoAlvo().getId(), null,
                efeito.getBonusAlvo() == null ? null : efeito.getBonusAlvo().getId(), null,
                "VantagemEfeito ID " + efeito.getId());
    }

    /** "Força Bruta · Anel da Força" quando o que vale vem de item. */
    private static String nomeNaConta(FichaVantagem fichaVantagem) {
        String nome = fichaVantagem.getVantagemConfig().getNome();
        return fichaVantagem.getPelosItens().isEmpty()
                ? nome : nome + " · " + String.join(", ", fichaVantagem.getPelosItens());
    }

    /** Quanto um efeito de vantagem soma num nível, para quem precisa descontar o que um item empresta. */
    int contribuicaoDe(VantagemEfeito efeito, int nivelVantagem, Ficha ficha, List<FichaAtributo> atributos) {
        if (nivelVantagem == 0) {
            return 0;
        }
        if (efeito.getTipoEfeito() != TipoEfeito.FORMULA_CUSTOMIZADA) {
            return calcularValorEfeito(efeito, nivelVantagem);
        }
        return efeito.getFormula() == null || efeito.getFormula().isBlank() ? 0 : avaliar(
                new FormulaDaFicha(TipoOrigem.VANTAGEM, null, false, efeito.getFormula(),
                        Map.of("nivel_vantagem", nivelVantagem), null, null, null, null,
                        "VantagemEfeito ID " + efeito.getId()),
                variaveisDeItem(ficha, atributos));
    }

    private OrigemValorResponse parcelaDeVantagem(FichaVantagem fichaVantagem, int valor) {
        VantagemConfig config = fichaVantagem.getVantagemConfig();
        return new OrigemValorResponse(TipoOrigem.VANTAGEM, nomeNaConta(fichaVantagem), valor,
                config.getTipoVantagem() == TipoVantagem.INSOLITUS, null, null);
    }

    /**
     * Zera todos os campos que serão recalculados a partir de efeitos de vantagem.
     * Chamado no início de aplicarEfeitosVantagens() para garantir idempotência (RN-007).
     * NÃO zera campos de entrada manual do Mestre.
     */
    private void zerarContribuicoesVantagens(
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            List<FichaVidaMembro> membros,
            FichaEssencia essencia) {

        atributos.forEach(a -> a.setOutros(zeroSeNulo(a.getOutrosGuardados())));
        aptidoes.forEach(a -> a.setOutros(0));
        bonus.forEach(b -> b.setVantagens(0));
        vida.setVt(0);
        membros.forEach(m -> m.setBonusVantagens(0));
        essencia.setVantagens(0);
    }

    /**
     * Zera os campos de contribuição de itens em bonus, vida e essência.
     * Chamado antes de aplicarEfeitosItens() para garantir idempotência.
     */
    private void zerarContribuicoesItens(
            List<FichaBonus> bonus,
            FichaVida vida,
            FichaEssencia essencia,
            FichaAmeaca ameaca) {

        bonus.forEach(b -> b.setItens(0));
        vida.setItens(0);
        essencia.setItens(0);
        ameaca.setItens(0);
        ameaca.setItensNegativos(0);
    }

    /**
     * Aplica os efeitos dos itens equipados nas entidades de ficha em memória.
     *
     * <p>Itens com duracaoAtual=0 são ignorados (item destruído ainda marcado como equipado).</p>
     * <p>Itens sem ItemConfig (customizados) são ignorados pois não têm efeitos definidos.</p>
     *
     * <p>Tipos suportados: BONUS_DERIVADO, BONUS_VIDA, BONUS_ESSENCIA, BONUS_ATRIBUTO, BONUS_APTIDAO.</p>
     */
    private List<FormulaDaFicha> aplicarEfeitosItens(
            Ficha ficha,
            List<FichaItem> itensEquipados,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            FichaEssencia essencia,
            FichaAmeaca ameaca,
            OrigensCalculo origens,
            boolean itemQuebra) {

        List<FormulaDaFicha> formulas = new ArrayList<>();
        int ameacaDosItens = 0;
        if (itensEquipados == null || itensEquipados.isEmpty()) return formulas;

        Map<Long, FichaBonus> bonusMap = bonus.stream()
                .filter(b -> b.getBonusConfig() != null)
                .collect(Collectors.toMap(b -> b.getBonusConfig().getId(), b -> b));

        Map<Long, FichaAtributo> atributosMap = atributos.stream()
                .filter(a -> a.getAtributoConfig() != null)
                .collect(Collectors.toMap(a -> a.getAtributoConfig().getId(), a -> a));

        Map<Long, FichaAptidao> aptidoesMap = aptidoes.stream()
                .filter(a -> a.getAptidaoConfig() != null)
                .collect(Collectors.toMap(a -> a.getAptidaoConfig().getId(), a -> a));

        for (FichaItem fichaItem : itensEquipados) {
            if (!fichaItem.isEquipado()) continue;

            // Item com durabilidade esgotada não aplica efeitos
            if (itemQuebra && fichaItem.getDuracaoAtual() != null && fichaItem.getDuracaoAtual() == 0) continue;

            // Primeiro os do catálogo (o item sem catálogo não tem), depois os próprios
            List<ItemEfeito> efeitos = fichaItem.getItemConfig() == null
                    ? List.of() : fichaItem.getItemConfig().getEfeitos();

            for (ItemEfeito efeito : efeitos) {
                if (efeito.getTipoEfeito() == null) continue;
                int valor = efeito.getValorFixo() != null ? efeito.getValorFixo() : 0;

                switch (efeito.getTipoEfeito()) {
                    case BONUS_DERIVADO -> {
                        if (efeito.getBonusAlvo() == null) {
                            log.warn("BONUS_DERIVADO (item) sem bonusAlvo — ItemEfeito ID {}", efeito.getId());
                            break;
                        }
                        FichaBonus alvoBonus = bonusMap.get(efeito.getBonusAlvo().getId());
                        if (alvoBonus != null) {
                            alvoBonus.setItens(alvoBonus.getItens() + valor);
                            origens.adicionar(alvoBonus, TipoOrigem.ITEM, fichaItem.getNome(), valor);
                        } else {
                            log.warn("BONUS_DERIVADO (item): FichaBonus não encontrada para BonusConfig ID {}",
                                    efeito.getBonusAlvo().getId());
                        }
                    }
                    case BONUS_VIDA -> {
                        vida.setItens(vida.getItens() + valor);
                        origens.adicionar(vida, TipoOrigem.ITEM, fichaItem.getNome(), valor);
                    }
                    case BONUS_ESSENCIA -> {
                        essencia.setItens(essencia.getItens() + valor);
                        origens.adicionar(essencia, TipoOrigem.ITEM, fichaItem.getNome(), valor);
                    }
                    case BONUS_ATRIBUTO -> {
                        if (efeito.getAtributoAlvo() == null) {
                            log.warn("BONUS_ATRIBUTO (item) sem atributoAlvo — ItemEfeito ID {}", efeito.getId());
                            break;
                        }
                        FichaAtributo alvoAtributo = atributosMap.get(efeito.getAtributoAlvo().getId());
                        if (alvoAtributo != null) {
                            alvoAtributo.setOutros(alvoAtributo.getOutros() + valor);
                            origens.adicionar(alvoAtributo, TipoOrigem.ITEM, fichaItem.getNome(), valor);
                        }
                    }
                    case BONUS_APTIDAO -> {
                        if (efeito.getAptidaoAlvo() == null) {
                            log.warn("BONUS_APTIDAO (item) sem aptidaoAlvo — ItemEfeito ID {}", efeito.getId());
                            break;
                        }
                        FichaAptidao alvoAptidao = aptidoesMap.get(efeito.getAptidaoAlvo().getId());
                        if (alvoAptidao != null) {
                            alvoAptidao.setOutros(alvoAptidao.getOutros() + valor);
                            origens.adicionar(alvoAptidao, TipoOrigem.ITEM, fichaItem.getNome(), valor);
                        }
                    }
                    case FORMULA_CUSTOMIZADA -> {
                        if (RegraEfeitoItem.temUmAlvo(efeito)) {
                            formulas.add(formulaDeItem(fichaItem.getNome(), efeito));
                        } else {
                            log.warn("Fórmula de item sem alvo — ItemEfeito ID {}", efeito.getId());
                        }
                    }
                    case EFEITO_DADO, BONUS_CARGA, DA_VANTAGEM, DA_CONDICAO, DA_HABILIDADE -> {
                        /* não entra em número nenhum aqui: a carga é do CargaService, o emprestado é do ItensQueDao */
                    }
                }
            }
            for (FichaItemEfeito proprio : fichaItem.getEfeitosProprios()) {
                int valor = proprio.getValor();
                Long configId = proprio.getAlvoConfigId();
                // Alvo que a ficha não tem (configuração excluída) é ignorado
                Object alvo = switch (proprio.getAlvo()) {
                    case ATRIBUTO -> atributosMap.get(configId);
                    case APTIDAO -> aptidoesMap.get(configId);
                    case BONUS -> bonusMap.get(configId);
                    case VIDA -> vida;
                    case ESSENCIA -> essencia;
                    case AMEACA -> ameaca;
                };
                if (alvo instanceof FichaAtributo a) {
                    a.setOutros(a.getOutros() + valor);
                } else if (alvo instanceof FichaAptidao a) {
                    a.setOutros(a.getOutros() + valor);
                } else if (alvo instanceof FichaBonus b) {
                    b.setItens(b.getItens() + valor);
                } else if (alvo instanceof FichaVida v) {
                    v.setItens(v.getItens() + valor);
                } else if (alvo instanceof FichaEssencia e) {
                    e.setItens(e.getItens() + valor);
                } else if (alvo instanceof FichaAmeaca) {
                    ameacaDosItens += valor;
                } else {
                    continue;
                }
                origens.adicionar(alvo, TipoOrigem.ITEM, fichaItem.getNome() + " · " + proprio.getNome(), valor);
            }
        }
        // A coluna não aceita negativo: o que passa do zero só existe durante o cálculo
        ameaca.setItens(Math.max(0, ameacaDosItens));
        ameaca.setItensNegativos(Math.min(0, ameacaDosItens));
        return formulas;
    }

    /** Fórmula de vantagem ou de item, com o alvo já resolvido e as variáveis que só ela enxerga. */
    private record FormulaDaFicha(TipoOrigem origem, String nome, boolean insolitus, String formula,
                                  Map<String, Integer> proprias, Long atributoId, Long aptidaoId, Long bonusId,
                                  AlvoEfeito alvoFixo, String referencia) {}

    private FormulaDaFicha formulaDeItem(String item, ItemEfeito efeito) {
        return new FormulaDaFicha(TipoOrigem.ITEM, item, false, efeito.getFormula(), Map.of(),
                efeito.getAtributoAlvo() == null ? null : efeito.getAtributoAlvo().getId(),
                efeito.getAptidaoAlvo() == null ? null : efeito.getAptidaoAlvo().getId(),
                efeito.getBonusAlvo() == null ? null : efeito.getBonusAlvo().getId(),
                efeito.getAlvoFormula(), "ItemEfeito ID " + efeito.getId());
    }

    /** Fórmulas em atributo: todas enxergam os totais de antes delas, para a ordem não mudar o resultado. */
    private void aplicarFormulasDeAtributo(
            Ficha ficha,
            List<FormulaDaFicha> formulas,
            List<FichaAtributo> atributos,
            OrigensCalculo origens) {

        Map<String, Integer> antes = variaveisDeItem(ficha, atributos);
        List<Runnable> somas = new ArrayList<>();
        for (FormulaDaFicha formula : formulas) {
            if (formula.atributoId() == null) continue;
            Long alvoId = formula.atributoId();
            int valor = avaliar(formula, antes);
            atributos.stream()
                    .filter(a -> a.getAtributoConfig() != null && a.getAtributoConfig().getId().equals(alvoId))
                    .findFirst()
                    .ifPresent(a -> somas.add(() -> {
                        a.setOutros(a.getOutros() + valor);
                        registrarFormula(origens, a, formula, valor);
                    }));
        }
        somas.forEach(Runnable::run);
    }

    /** As outras fórmulas usam os totais finais dos atributos. */
    private void aplicarDemaisFormulas(
            Ficha ficha,
            List<FormulaDaFicha> formulas,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaBonus> bonus,
            FichaVida vida,
            FichaEssencia essencia,
            OrigensCalculo origens) {

        if (formulas.isEmpty()) return;

        Map<String, Integer> finais = variaveisDeItem(ficha, atributos);
        for (FormulaDaFicha formula : formulas) {
            if (formula.atributoId() != null) continue;
            int valor = avaliar(formula, finais);
            if (formula.aptidaoId() != null) {
                aptidoes.stream()
                        .filter(a -> a.getAptidaoConfig() != null
                                && a.getAptidaoConfig().getId().equals(formula.aptidaoId()))
                        .findFirst()
                        .ifPresent(a -> {
                            a.setOutros(a.getOutros() + valor);
                            registrarFormula(origens, a, formula, valor);
                        });
            } else if (formula.bonusId() != null) {
                bonus.stream()
                        .filter(b -> b.getBonusConfig() != null
                                && b.getBonusConfig().getId().equals(formula.bonusId()))
                        .findFirst()
                        .ifPresent(b -> {
                            if (formula.origem() == TipoOrigem.VANTAGEM) {
                                b.setVantagens(b.getVantagens() + valor);
                            } else {
                                b.setItens(b.getItens() + valor);
                            }
                            registrarFormula(origens, b, formula, valor);
                        });
            } else if (formula.alvoFixo() == AlvoEfeito.VIDA) {
                vida.setItens(vida.getItens() + valor);
                registrarFormula(origens, vida, formula, valor);
            } else if (formula.alvoFixo() == AlvoEfeito.ESSENCIA) {
                essencia.setItens(essencia.getItens() + valor);
                registrarFormula(origens, essencia, formula, valor);
            }
        }
    }

    private Map<String, Integer> variaveisDeItem(Ficha ficha, List<FichaAtributo> atributos) {
        Map<String, Integer> variaveis = buildVariaveisAtributos(atributos);
        variaveis.put("nivel", ficha.getNivel() != null ? ficha.getNivel() : 1);
        return variaveis;
    }

    /** Fórmula que não dá para calcular vale zero: não derruba a ficha. */
    private int avaliar(FormulaDaFicha formula, Map<String, Integer> variaveis) {
        Map<String, Integer> todas = new HashMap<>(variaveis);
        todas.putAll(formula.proprias());
        try {
            double resultado = formulaEvaluatorService.calcularDerivado(formula.formula(), todas);
            if (Double.isFinite(resultado)) {
                return (int) Math.round(resultado);
            }
            Medidas.falhaDeCalculo(Medidas.Calculo.EFEITO);
            log.warn("Fórmula sem resultado — {}", formula.referencia());
        } catch (Exception e) {
            Medidas.falhaDeCalculo(Medidas.Calculo.EFEITO);
            log.warn("Erro na fórmula — {}: {}", formula.referencia(), e.getMessage());
        }
        return 0;
    }

    private void registrarFormula(OrigensCalculo origens, Object alvo, FormulaDaFicha formula, int valor) {
        origens.adicionar(alvo, new OrigemValorResponse(formula.origem(), formula.nome(), valor, formula.insolitus(),
                formula.formula(), null));
    }

    /**
     * Calcula o valor numérico de um efeito para um dado nível de vantagem.
     * Fórmula: (valorFixo ?? 0) + (valorPorNivel ?? 0) * nivelVantagem
     */
    private int calcularValorEfeito(VantagemEfeito efeito, int nivelVantagem) {
        double valorFixo = efeito.getValorFixo() != null ? efeito.getValorFixo().doubleValue() : 0.0;
        double valorPorNivel = efeito.getValorPorNivel() != null ? efeito.getValorPorNivel().doubleValue() : 0.0;
        return (int) Math.round(valorFixo + valorPorNivel * nivelVantagem);
    }
}
