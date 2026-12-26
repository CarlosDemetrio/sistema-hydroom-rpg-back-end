package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** A situação inteira, não um passo: pedido repetido não conta duas vezes. */
public record AnotarRenascimentosRequest(
        @NotNull @Min(0) Integer renascimentos,
        @NotNull @Min(0) Integer ascensoes,
        /** Avança mesmo sem a Glória da etapa. */
        Boolean passarPorCima) {
}
