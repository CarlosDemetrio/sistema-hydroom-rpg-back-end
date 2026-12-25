package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** {@code ate}: o maior {@code publicadoEm} que a tela mostrou. */
public record MuralLidoRequest(
        @NotNull(message = ValidationMessages.CAMPO_OBRIGATORIO)
        LocalDateTime ate
) {}
