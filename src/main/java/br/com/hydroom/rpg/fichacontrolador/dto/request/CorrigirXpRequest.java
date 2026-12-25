package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Correção de XP (Mestre): {@code xp} com sinal. {@code simular} mostra o resultado sem gravar. */
public record CorrigirXpRequest(
        @NotNull(message = ValidationMessages.Ficha.XP_OBRIGATORIO)
        @JsonDeserialize(using = QuantiaInteira.class) Long xp,

        @NotBlank(message = ValidationMessages.Ficha.MOTIVO_OBRIGATORIO)
        @Size(max = 500, message = ValidationMessages.Ficha.MOTIVO_TAMANHO)
        String motivo,

        Long corrigeId,

        Boolean simular
) {}
