package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TransferirItemRequest(@NotNull Long fichaDestinoId, @NotNull @Min(1) Integer quantidade) {
}
