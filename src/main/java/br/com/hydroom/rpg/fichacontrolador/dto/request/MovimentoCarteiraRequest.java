package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record MovimentoCarteiraRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String id,
        @Size(max = 200) String motivo,
        @NotEmpty @Size(max = 100) List<@Valid @NotNull Item> itens
) {
    /** Positivo ganha, negativo gasta. */
    public record Item(@NotNull Long moedaId, @NotNull Long valor) {}
}
