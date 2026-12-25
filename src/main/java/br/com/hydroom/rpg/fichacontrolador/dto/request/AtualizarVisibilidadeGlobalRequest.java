package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;

public record AtualizarVisibilidadeGlobalRequest(
    @NotNull(message = "Informe se o NPC fica visível para todos")
    Boolean visivelGlobalmente
) {}
