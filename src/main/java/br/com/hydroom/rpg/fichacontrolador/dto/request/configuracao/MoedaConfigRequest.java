package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.*;

public record MoedaConfigRequest(
        @NotNull Long jogoId,
        @NotBlank @Size(max = 50) String nome,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Cor deve ser hexadecimal ex: #9d9d9d") String cor,
        @Min(1) Integer ordemExibicao,
        @Min(1) @Max(1_000_000_000_000L) Long relacao,
        Boolean precoCatalogo
) {}
