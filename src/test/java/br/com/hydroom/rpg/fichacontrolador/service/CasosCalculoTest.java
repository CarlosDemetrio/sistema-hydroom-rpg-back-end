package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Casos de cálculo compartilhados com o front ({@code calculos/casos-calculo.json}).
 * O esperado de cada caso vem das regras escritas, não do código.
 */
@DisplayName("Casos de cálculo compartilhados entre back e front")
class CasosCalculoTest {

    private final FormulaEvaluatorService formulas = new FormulaEvaluatorService();
    private final FichaCalculationService calculo = new FichaCalculationService(formulas);

    static Stream<Arguments> casos() throws IOException {
        try (InputStream in = CasosCalculoTest.class.getResourceAsStream("/calculos/casos-calculo.json")) {
            return new ObjectMapper().readTree(in).get("casos").valueStream()
                    .map(c -> Arguments.of(Named.of(c.get("nome").asString(), c)));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casos")
    void confereCaso(JsonNode caso) {
        assertThat(calcular(caso.get("tipo").asString(), caso.get("entrada")))
                .isEqualTo(caso.get("esperado").asDouble());
    }

    private double calcular(String tipo, JsonNode e) {
        return switch (tipo) {
            case "impeto" -> calculo.calcularImpeto(
                    FichaAtributo.builder().total(i(e, "total")).build(),
                    AtributoConfig.builder().formulaImpeto(e.get("formula").asString()).build());
            case "bonus" -> {
                Map<String, Integer> valores = new HashMap<>();
                e.get("valores").propertyNames().forEach(s -> valores.put(s, i(e.get("valores"), s)));
                yield calculo.calcularBaseBonus(new FichaBonus(),
                        BonusConfig.builder().formulaBase(e.get("formula").asString()).build(), valores);
            }
            case "custo" -> formulas.calcularCustoVantagem(
                    e.get("formula").asString(), i(e, "custoBase"), i(e, "nivel"));
            case "custoProximoNivel" -> formulas.custoDoProximoNivel(e.get("formula").asString(),
                    i(e, "nivelAtual"), i(e, "custoPago"), ModoCustoVantagem.valueOf(e.get("modo").asString()));
            case "vida" -> calculo.calcularVidaTotal(
                    ficha(e),
                    FichaVida.builder().vt(i(e, "vt")).itens(i(e, "itens")).outros(i(e, "outros"))
                            .inicial(e.has("inicial") ? i(e, "inicial") : null).build(),
                    i(e, "vig"));
            case "ameacaEtapas" -> FichaCalculationService.ameacaDasEtapas(i(e, "renascimentos"), i(e, "ascensoes"),
                    i(e, "porRenascimento"), i(e, "porAscensao"));
            case "membro" -> calculo.calcularVidaMembro(
                    FichaVidaMembro.builder().bonusVantagens(i(e, "bonus")).build(),
                    i(e, "vidaTotal"),
                    new BigDecimal(e.get("porcentagem").asString()));
            case "essencia" -> calculo.calcularEssenciaTotal(
                    ficha(e),
                    FichaEssencia.builder()
                            .vantagens(i(e, "vantagens")).itens(i(e, "itens")).outros(i(e, "outros")).build(),
                    i(e, "vig"), i(e, "sab"));
            case "ameaca" -> calculo.calcularAmeacaTotal(
                    Ficha.builder().nivel(i(e, "nivel")).build(),
                    FichaAmeaca.builder().itens(i(e, "itens")).titulos(i(e, "titulos"))
                            .renascimentos(i(e, "renascimentos")).outros(i(e, "outros")).build());
            case "atributo" -> calculo.calcularTotalAtributo(
                    FichaAtributo.builder().base(i(e, "base")).nivel(i(e, "nivel")).outros(i(e, "outros")).build());
            case "aptidao" -> {
                FichaAptidao aptidao = FichaAptidao.builder().base(i(e, "base")).sorte(i(e, "sorte"))
                        .classe(i(e, "classe")).outros(i(e, "outros")).build();
                aptidao.recalcularTotal();
                yield aptidao.getTotal();
            }
            case "bonusTotal" -> calculo.calcularTotalBonus(
                    FichaBonus.builder().base(i(e, "base")).vantagens(i(e, "vantagens")).classe(i(e, "classe"))
                            .itens(i(e, "itens")).gloria(i(e, "gloria")).outros(i(e, "outros")).build());
            // informada nula: o PUT /vida veio sem vidaAtual
            case "vidaAtual" -> FichaCalculationService.vidaAtualAposGravar(i(e, "vidaTotal"), i(e, "vidaTotal"), i(e, "vidaAtual"),
                    e.get("informada").isNull() ? null : i(e, "informada"), i(e, "danoNovo"));
            case "membroPerdido" -> FichaVidaMembro.builder().vida(i(e, "vida")).danoRecebido(i(e, "dano")).build()
                    .isPerdido() ? 1 : 0;

            case "golpeMembro" -> golpe(e).membro();
            case "golpeDano" -> golpe(e).danoNovo();
            case "golpeVida" -> golpe(e).naVida();

            default -> throw new IllegalArgumentException("Tipo de caso desconhecido: " + tipo);
        };
    }

    private static FichaCalculationService.GolpeNoMembro golpe(JsonNode e) {
        return FichaCalculationService.golpeNoMembro(i(e, "vida"), i(e, "dano"), i(e, "valor"),
                e.get("continua").asBoolean());
    }

    private static Ficha ficha(JsonNode e) {
        return Ficha.builder().nivel(i(e, "nivel")).renascimentos(i(e, "renascimentos")).build();
    }

    private static int i(JsonNode no, String campo) {
        return no.get(campo).asInt();
    }
}
