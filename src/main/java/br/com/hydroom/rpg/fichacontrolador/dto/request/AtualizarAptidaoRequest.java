package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * DTO de entrada para atualizar os valores de uma aptidão de uma ficha.
 */
public record AtualizarAptidaoRequest(
    @NotNull(message = "aptidaoConfigId é obrigatório")
    Long aptidaoConfigId,

    @Min(value = 0, message = "base não pode ser negativo")
    Integer base,

    @Min(value = -999, message = "A sorte vai de −999 a 999")
    @Max(value = 999, message = "A sorte vai de −999 a 999")
    Integer sorte,

    Integer classe
) {}
