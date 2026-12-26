package br.com.hydroom.rpg.fichacontrolador.dto.request.ia;

import jakarta.validation.constraints.NotNull;

public record LigarIaRequest(@NotNull(message = "Informe se fica ligado ou desligado") Boolean ligada) {
}
