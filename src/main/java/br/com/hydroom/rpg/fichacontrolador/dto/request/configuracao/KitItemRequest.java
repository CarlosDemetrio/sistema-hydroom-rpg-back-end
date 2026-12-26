package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.*;

public record KitItemRequest(
    @NotNull Long itemConfigId,
    @NotNull @Min(1) @Max(99) Integer quantidade
) {}
