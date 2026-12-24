package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.FormulaValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("FormulaEvaluatorService - validarFormula")
class FormulaEvaluatorServiceTest {

    private final FormulaEvaluatorService service = new FormulaEvaluatorService();

    @Test
    @DisplayName("Fórmula válida com variáveis corretas retorna ok")
    void formulaValida_retornaOk() {
        FormulaValidationResult result = service.validarFormula("FOR + AGI", Set.of("FOR", "AGI"));
        assertThat(result.valid()).isTrue();
        assertThat(result.variaveisInvalidas()).isEmpty();
        assertThat(result.erroSintaxe()).isNull();
    }

    @Test
    @DisplayName("Fórmula com variável não permitida retorna variaveisInvalidas")
    void formulaComVariavelInvalida_retornaVariaveisInvalidas() {
        FormulaValidationResult result = service.validarFormula("FOR + XYZ", Set.of("FOR", "AGI"));
        assertThat(result.valid()).isFalse();
        assertThat(result.variaveisInvalidas()).containsExactly("XYZ");
        assertThat(result.erroSintaxe()).isNull();
    }

    @Test
    @DisplayName("Fórmula com sintaxe inválida retorna erroSintaxe")
    void formulaComSintaxeInvalida_retornaErroSintaxe() {
        FormulaValidationResult result = service.validarFormula("FLOOR(FOR", Set.of("FOR"));
        assertThat(result.valid()).isFalse();
        assertThat(result.erroSintaxe()).isNotNull();
        assertThat(result.variaveisInvalidas()).isEmpty();
    }

    @Test
    @DisplayName("Fórmula vazia retorna erroSintaxe")
    void formulaVazia_retornaErroSintaxe() {
        FormulaValidationResult result = service.validarFormula("", Set.of("FOR"));
        assertThat(result.valid()).isFalse();
        assertThat(result.erroSintaxe()).isNotNull();
    }

    @Test
    @DisplayName("Fórmula nula retorna erroSintaxe")
    void formulaNula_retornaErroSintaxe() {
        FormulaValidationResult result = service.validarFormula(null, Set.of("FOR"));
        assertThat(result.valid()).isFalse();
        assertThat(result.erroSintaxe()).isNotNull();
    }

    @Test
    @DisplayName("Funções matemáticas não são tratadas como variáveis")
    void funcoesMatematicas_naoSaoVariaveis() {
        FormulaValidationResult result = service.validarFormula("FLOOR(FOR + AGI)", Set.of("FOR", "AGI"));
        assertThat(result.valid()).isTrue();
    }

    @Test
    @DisplayName("Fórmula com total (variável de impeto) é válida")
    void formulaComTotal_eValida() {
        FormulaValidationResult result = service.validarFormula("total * 2", Set.of("total"));
        assertThat(result.valid()).isTrue();
    }

    @Test
    @DisplayName("Validação é case-insensitive para variáveis permitidas")
    void validacaoCaseInsensitive() {
        FormulaValidationResult result = service.validarFormula("for + agi", Set.of("FOR", "AGI"));
        assertThat(result.valid()).isTrue();
    }

    @Test
    @DisplayName("min(total / 20, 3) com total 80 dá 3 e a fórmula é aceita no cadastro")
    void min_eCalculadoEValidado() {
        assertThat(service.calcularImpeto("min(total / 20, 3)", 80)).isEqualTo(3.0);
        assertThat(service.validarFormula("min(total / 20, 3)", Set.of("total")).valid()).isTrue();
        assertThat(service.isValid("MIN(total / 20, 3)", "total")).isTrue();
    }

    @Test
    @DisplayName("max retorna o maior dos dois valores")
    void max_eCalculado() {
        assertThat(service.calcularImpeto("MAX(total, 3)", 1)).isEqualTo(3.0);
    }

    @Test
    @DisplayName("Sigla em minúsculas é calculada como a validação promete")
    void siglaMinuscula_eCalculada() {
        assertThat(service.calcularDerivado("for+Agi", java.util.Map.of("FOR", 10, "AGI", 4))).isEqualTo(14.0);
        assertThat(service.calcularImpeto("TOTAL * 2", 5)).isEqualTo(10.0);
        assertThat(service.isValid("for + agi", "FOR", "AGI")).isTrue();
    }

    @Test
    @DisplayName("Sigla que contém nome de função não é alterada")
    void siglaContendoNomeDeFuncao_eMantida() {
        assertThat(service.validarFormula("MAXV", Set.of("FOR")).variaveisInvalidas()).containsExactly("MAXV");
        assertThat(service.calcularDerivado("MAXV + ABSX", java.util.Map.of("MAXV", 2, "ABSX", 3))).isEqualTo(5.0);
        assertThat(service.calcularDerivado("MAX (MAXV, 1)", java.util.Map.of("MAXV", 2))).isEqualTo(2.0);
    }
}
