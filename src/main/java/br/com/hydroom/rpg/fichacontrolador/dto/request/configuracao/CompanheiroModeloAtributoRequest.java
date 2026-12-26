package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CompanheiroModeloAtributoRequest(
    @NotNull(message = "Escolha o atributo")
    Long atributoId,

    @NotNull(message = "Valor base é obrigatório")
    @Min(value = 0, message = "O valor base não pode ser negativo")
    @Max(value = 9999, message = "O valor base vai até 9999")
    Integer valorBase,

    @NotNull(message = "Informe quanto cresce por nível")
    @Min(value = 0, message = "O crescimento por nível vai de 0 a 20")
    @Max(value = 20, message = "O crescimento por nível vai de 0 a 20")
    Integer porNivel
) {}
