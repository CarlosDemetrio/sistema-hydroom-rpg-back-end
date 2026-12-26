package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ConflitoRequest(@NotNull @Valid Lado ladoA, @NotNull @Valid Lado ladoB) {

    public record Lado(@Size(max = 60) String nome,
                       @NotEmpty @Size(max = 20) List<@NotNull Long> fichaIds) {}
}
