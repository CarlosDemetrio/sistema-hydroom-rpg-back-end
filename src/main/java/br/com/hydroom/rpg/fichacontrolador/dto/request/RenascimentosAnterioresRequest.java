package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** A situação inteira de quem já renasceu fora do aplicativo. Informar de novo corrige o que se informou. */
public record RenascimentosAnterioresRequest(
        @NotNull @Min(0) Integer renascimentos,
        @NotNull @Min(0) Integer ascensoes,
        /** Até que nível foi cada ciclo; nulo é o maior nível da tabela. */
        @Min(1) @Max(999) Integer nivelDosCiclos,
        /** Nulo: calcular pela tabela. */
        @Min(0) @Max(999_999) Integer pontosAptidao,
        @Min(0) @Max(999_999) Integer pontosVantagem,
        /** Só os que mudam. */
        @Size(max = 200) List<@NotNull @Valid Atributo> atributos,
        /** Só os que mudam. */
        @Size(max = 200) List<@NotNull @Valid Bonus> bonus,
        Boolean simular) {

    /**
     * {@code outros} é o valor final, como a ficha mostra: com raça, itens e efeitos. Só a diferença fica
     * guardada. Nulo não muda.
     */
    public record Atributo(@NotNull Long atributoConfigId, @NotNull @Min(0) @Max(999_999) Integer base,
                           @NotNull @Min(0) @Max(999_999) Integer nivel,
                           @Min(-999_999) @Max(999_999) Integer outros) {
    }

    /** {@code outros} é o valor final. */
    public record Bonus(@NotNull Long bonusConfigId, @NotNull @Min(-999_999) @Max(999_999) Integer outros) {
    }
}
