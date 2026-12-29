package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Aparência escolhida neste aparelho. Campo nulo mantém o gravado.
 * A lista de temas e de modelos mora nas telas: aqui só o formato.
 */
public record AtualizarPreferenciasRequest(
        @Pattern(regexp = "[a-z0-9-]{1,30}", message = "Tema inválido") String tema,
        @Pattern(regexp = "claro|escuro|aparelho", message = "Aparência inválida") String aparencia,
        @Valid Dado dado) {

    public record Dado(
            @NotNull @Pattern(regexp = "[a-z0-9-]{1,30}", message = "Modelo inválido") String modelo,
            @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "Cor inválida") String corDado,
            @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "Cor inválida") String corNumero) {}
}
