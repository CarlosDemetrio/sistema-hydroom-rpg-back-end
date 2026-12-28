package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import jakarta.validation.constraints.NotNull;

public record QueroRolarRequest(@NotNull Boolean quer) {
}
