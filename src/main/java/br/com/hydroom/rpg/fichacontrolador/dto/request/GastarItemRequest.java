package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code chave}, gerada no aparelho, faz o mesmo toque valer uma vez só. */
public record GastarItemRequest(@NotNull @Min(1) Integer quantidade, @Size(max = 40) String chave) {
}
