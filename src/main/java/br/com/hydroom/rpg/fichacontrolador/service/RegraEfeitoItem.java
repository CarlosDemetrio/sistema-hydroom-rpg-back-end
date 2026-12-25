package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.FormulaValidationResult;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** O que um efeito de fórmula ou de dado precisa ter para entrar na conta. */
@Component
@RequiredArgsConstructor
public class RegraEfeitoItem {

    private final ConfiguracaoAtributoRepository atributoRepository;
    private final FormulaEvaluatorService formulaEvaluatorService;

    /** Fórmula de item: {@code nivel} do personagem e as siglas dos atributos do jogo. */
    public FormulaValidationResult validar(String formula, Long jogoId) {
        Set<String> variaveis = Stream.concat(Stream.of("nivel"),
                        atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                                .map(AtributoConfig::getAbreviacao))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        FormulaValidationResult resultado = formulaEvaluatorService.validarFormula(formula, variaveis);
        return resultado.valid() ? calcular(formula, variaveis) : resultado;
    }

    /** O validador não pega operador sobrando ({@code nivel +}): só calculando aparece. */
    private FormulaValidationResult calcular(String formula, Set<String> variaveis) {
        try {
            formulaEvaluatorService.calcularDerivado(formula,
                    variaveis.stream().collect(Collectors.toMap(v -> v, v -> 2)));
        } catch (ArithmeticException e) {
            // Divisão por zero com estes valores de ensaio não é erro de escrita
        } catch (RuntimeException e) {
            if (!(e.getCause() instanceof ArithmeticException)) {
                return FormulaValidationResult.erroSintaxe("Fórmula inválida: " + e.getMessage());
            }
        }
        return FormulaValidationResult.ok();
    }

    public static boolean temUmAlvo(ItemEfeito efeito) {
        return Stream.of(efeito.getAtributoAlvo(), efeito.getAptidaoAlvo(), efeito.getBonusAlvo(),
                efeito.getAlvoFormula()).filter(Objects::nonNull).count() == 1;
    }

    /** O que falta num efeito gravado antes destas regras; nulo quando está inteiro. */
    public String problema(ItemEfeito efeito) {
        if (efeito.getTipoEfeito() == TipoItemEfeito.EFEITO_DADO) {
            return efeito.getDadoFaces() == null ? "Falta informar as faces do dado." : null;
        }
        if (efeito.getTipoEfeito() != TipoItemEfeito.FORMULA_CUSTOMIZADA) {
            return null;
        }
        if (!temUmAlvo(efeito)) {
            return "Falta escolher onde a fórmula soma.";
        }
        return validar(efeito.getFormula(), efeito.getItemConfig().getJogo().getId()).valid()
                ? null : "A fórmula usa uma sigla que não existe.";
    }
}
