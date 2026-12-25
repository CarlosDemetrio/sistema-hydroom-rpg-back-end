package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.exception.DadosInvalidosException;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.FormulaValidationResult;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.objecthunter.exp4j.function.Function;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Service para avaliar fórmulas matemáticas em linguagem natural.
 * Usa exp4j para parsing seguro de expressões.
 *
 * Fórmulas suportadas:
 * - Operadores: +, -, *, /, ^, %
 * - Funções: min(a,b), max(a,b), abs(x), sqrt(x), ceil(x), floor(x)
 * - Variáveis: total, nivel, base, FOR, AGI, VIG, SAB, INT, INTU, AST
 *
 * Exemplos:
 * - "total * 8" (Força: carga em kg; padrão, o Mestre configura)
 * - "total / 3" (Agilidade: um terço)
 * - "min(total / 20, 3)" (Intuição: mínimo entre divisão ou 3)
 * - "(FOR + AGI) / 2" (BBA: média de Força e Agilidade)
 *
 * @author Carlos Demétrio
 */
@Service
public class FormulaEvaluatorService {

    private static final String FORMULA_INVALIDA =
            "Fórmula inválida. Confira os sinais, os parênteses e se não falta nenhum valor.";

    /** exp4j não traz min nem max: precisam ser registradas em todo ExpressionBuilder. */
    private static final Function MIN = new Function("min", 2) {
        @Override
        public double apply(double... a) {
            return Math.min(a[0], a[1]);
        }
    };

    private static final Function MAX = new Function("max", 2) {
        @Override
        public double apply(double... a) {
            return Math.max(a[0], a[1]);
        }
    };

    /**
     * Avalia uma fórmula com variáveis contextuais.
     *
     * @param formula Expressão matemática (ex: "total * 3", "min(total/20, 3)")
     * @param variables Mapa de variáveis (ex: {"total": 15.0, "nivel": 5.0})
     * @return Resultado calculado arredondado para 2 casas decimais
     * @throws DadosInvalidosException se fórmula inválida
     */
    public double evaluate(String formula, Map<String, Double> variables) {
        if (formula == null || formula.isBlank()) {
            throw new DadosInvalidosException("Fórmula não pode ser vazia");
        }

        try {
            // Normalizar fórmula (lowercase para funções)
            String normalizedFormula = alinharVariaveis(normalizeFormula(formula), variables.keySet());

            // Construir expressão com exp4j
            ExpressionBuilder builder = new ExpressionBuilder(normalizedFormula)
                    .functions(MIN, MAX);

            // Adicionar variáveis
            variables.keySet().forEach(builder::variable);

            Expression expression = builder.build();

            // Setar valores das variáveis
            variables.forEach(expression::setVariable);

            // Calcular
            double result = expression.evaluate();

            // Arredondar para 2 casas decimais
            return Math.round(result * 100.0) / 100.0;

        } catch (ArithmeticException e) {
            throw new DadosInvalidosException("A fórmula divide por zero: '" + formula + "'", e);
        } catch (Exception e) {
            // O texto da biblioteca é em inglês: fica só na causa
            throw new DadosInvalidosException(FORMULA_INVALIDA + " Fórmula: '" + formula + "'", e);
        }
    }

    /**
     * Valida se uma fórmula é válida (sem executar).
     *
     * @param formula Fórmula a validar
     * @param expectedVariables Variáveis esperadas na fórmula
     * @return true se fórmula válida, false caso contrário
     */
    public boolean isValid(String formula, String... expectedVariables) {
        if (formula == null || formula.isBlank()) {
            return false;
        }

        try {
            String normalizedFormula = alinharVariaveis(normalizeFormula(formula), List.of(expectedVariables));
            ExpressionBuilder builder = new ExpressionBuilder(normalizedFormula)
                    .functions(MIN, MAX);

            // Declarar variáveis esperadas
            for (String var : expectedVariables) {
                builder.variable(var);
            }

            // Tentar construir (valida sintaxe)
            Expression expression = builder.build();

            // Validar que todas as variáveis foram declaradas
            conferir(expression, List.of(expectedVariables));

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static final Set<String> FUNCOES_CONHECIDAS = Set.of("floor", "ceil", "min", "max", "abs", "sqrt");
    private static final Pattern FUNCAO_MAIUSCULA_PATTERN =
            Pattern.compile("\\b(MIN|MAX|ABS|SQRT|CEIL|FLOOR)(?=\\s*\\()");
    private static final Pattern VARIAVEL_PATTERN = Pattern.compile("[\\p{L}_][\\p{L}0-9_.]*");

    /**
     * Valida uma fórmula contra um conjunto dinâmico de variáveis permitidas.
     *
     * <p>Verifica sintaxe e se todas as variáveis usadas estão no conjunto permitido.
     * Funções matemáticas conhecidas (floor, ceil, min, max, abs, sqrt) são ignoradas.</p>
     *
     * @param formula             Fórmula a validar
     * @param variaveisPermitidas Conjunto de variáveis aceitas (case-insensitive)
     * @return resultado estruturado da validação
     */
    public FormulaValidationResult validarFormula(String formula, Set<String> variaveisPermitidas) {
        if (formula == null || formula.isBlank()) {
            return FormulaValidationResult.erroSintaxe("Fórmula não pode ser vazia.");
        }

        String normalized = normalizeFormula(formula);

        // Passo 1: extrair tokens que parecem variáveis (antes da checagem de sintaxe)
        Set<String> variaveisUsadas = extrairVariaveis(normalized);

        // Passo 2: testar sintaxe declarando TODAS as variáveis extraídas (evita erro por variável desconhecida)
        try {
            ExpressionBuilder builder = new ExpressionBuilder(normalized)
                    .functions(MIN, MAX);
            variaveisUsadas.forEach(builder::variable);
            conferir(builder.build(), variaveisUsadas);
        } catch (Exception e) {
            return FormulaValidationResult.erroSintaxe(FORMULA_INVALIDA);
        }

        // Passo 3: verificar se alguma variável usada não está no conjunto permitido (case-insensitive)
        Set<String> permitidasUpper = variaveisPermitidas.stream()
            .map(String::toUpperCase)
            .collect(Collectors.toSet());

        List<String> invalidas = variaveisUsadas.stream()
            .filter(v -> !permitidasUpper.contains(v.toUpperCase()))
            .sorted()
            .toList();

        if (!invalidas.isEmpty()) {
            return FormulaValidationResult.variaveisInvalidas(invalidas);
        }

        return FormulaValidationResult.ok();
    }

    /** O {@code validate} não pega operador sobrando ({@code nivel +}): só calculando aparece. */
    private static void conferir(Expression expressao, Collection<String> variaveis) {
        variaveis.forEach(v -> expressao.setVariable(v, 2));
        try {
            expressao.evaluate();
        } catch (ArithmeticException e) {
            // Divisão por zero com estes valores de ensaio não é erro de escrita
        }
    }

    /**
     * Extrai tokens que parecem variáveis da fórmula.
     * Exclui chamadas de funções (token seguido de '(') e funções matemáticas conhecidas.
     */
    private Set<String> extrairVariaveis(String formula) {
        Set<String> variaveis = new LinkedHashSet<>();
        Matcher matcher = VARIAVEL_PATTERN.matcher(formula);
        while (matcher.find()) {
            String token = matcher.group();
            int end = matcher.end();
            boolean isFunctionCall = end < formula.length() && formula.charAt(end) == '(';
            if (!isFunctionCall && !FUNCOES_CONHECIDAS.contains(token.toLowerCase())) {
                variaveis.add(token);
            }
        }
        return variaveis;
    }

    /**
     * Reescreve cada variável da fórmula com a grafia declarada, pois o exp4j diferencia
     * maiúsculas de minúsculas e as siglas do sistema não.
     */
    private String alinharVariaveis(String formula, Collection<String> variaveis) {
        Map<String, String> porNome = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        variaveis.forEach(v -> porNome.put(v, v));

        return VARIAVEL_PATTERN.matcher(formula).replaceAll(m -> {
            String token = m.group();
            boolean isFunctionCall = m.end() < formula.length() && formula.charAt(m.end()) == '(';
            if (isFunctionCall || variaveis.contains(token)) {
                return token;
            }
            return porNome.getOrDefault(token, token);
        });
    }

    /**
     * Normaliza fórmula para formato exp4j.
     * Converte funções maiúsculas para minúsculas.
     *
     * @param formula Fórmula original
     * @return Fórmula normalizada
     */
    private String normalizeFormula(String formula) {
        return FUNCAO_MAIUSCULA_PATTERN.matcher(formula)
                .replaceAll(m -> m.group().toLowerCase())
                .trim();
    }

    /**
     * Calcula ímpeto de um atributo.
     *
     * @param formula Fórmula do ímpeto (ex: "total * 3")
     * @param totalAtributo Valor total do atributo
     * @return Valor do ímpeto calculado
     */
    public double calcularImpeto(String formula, int totalAtributo) {
        Map<String, Double> vars = Map.of("total", (double) totalAtributo);
        return evaluate(formula, vars);
    }

    /**
     * Calcula stat derivado (BBA, BBM, Reflexo, etc.).
     *
     * @param formula Fórmula do stat (ex: "(FOR + AGI) / 2")
     * @param atributos Mapa de atributos com abreviações (FOR, AGI, etc.)
     * @return Valor do stat calculado
     */
    public double calcularDerivado(String formula, Map<String, Integer> atributos) {
        // Converter Integer -> Double
        Map<String, Double> vars = atributos.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().doubleValue()
                ));
        return evaluate(formula, vars);
    }

    /**
     * Calcula custo de vantagem baseado em fórmula.
     *
     * @param formula Fórmula do custo (ex: "custo_base * nivel_vantagem")
     * @param custoBase Custo base da vantagem
     * @param nivelVantagem Nível da vantagem
     * @return Custo calculado
     */
    public int calcularCustoVantagem(String formula, int custoBase, int nivelVantagem) {
        Map<String, Double> vars = Map.of(
                "custo_base", (double) custoBase,
                "nivel_vantagem", (double) nivelVantagem,
                // "nivel" é sinônimo em fórmula de custo: as vantagens padrão e a tela usam assim
                "nivel", (double) nivelVantagem
        );
        return (int) Math.ceil(evaluate(formula, vars));
    }

    /**
     * Pontos que o próximo nível custa para quem já pagou {@code custoPago} até o nível atual.
     * {@code nivelAtual} zero é quem ainda não tem a vantagem.
     * Em TOTAL nunca é menos que zero: trocar o modo ou baratear a fórmula não devolve pontos.
     */
    public int custoDoProximoNivel(String formula, int nivelAtual, int custoPago, ModoCustoVantagem modo) {
        int custo = calcularCustoVantagem(formula, 0, nivelAtual + 1);
        return modo == ModoCustoVantagem.POR_NIVEL || nivelAtual == 0 ? custo : Math.max(0, custo - custoPago);
    }

    /**
     * Testa uma fórmula com valores de exemplo.
     * Útil para debug e validação de fórmulas customizadas.
     *
     * @param formula Fórmula a testar
     * @param testValues Valores de teste
     * @return Resultado do teste
     */
    public String testFormula(String formula, Map<String, Double> testValues) {
        try {
            double result = evaluate(formula, testValues);
            return String.format("Fórmula válida. Resultado: %.2f", result);
        } catch (Exception e) {
            return "Fórmula inválida: " + e.getMessage();
        }
    }
}
