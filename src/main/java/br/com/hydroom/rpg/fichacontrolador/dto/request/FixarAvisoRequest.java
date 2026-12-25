package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.NotNull;

public record FixarAvisoRequest(
        @NotNull(message = ValidationMessages.CAMPO_OBRIGATORIO)
        Boolean fixado
) {}
