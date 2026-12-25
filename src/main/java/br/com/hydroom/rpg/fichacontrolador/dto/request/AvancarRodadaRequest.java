package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.*;

import java.util.List;

public record AvancarRodadaRequest(
        /** Gerado no aparelho: o mesmo toque avança uma vez só. */
        @NotNull(message = "Informe o identificador da ação")
        @Pattern(regexp = "[A-Za-z0-9-]{8,24}", message = "Identificador de ação inválido")
        String acaoId,

        @NotEmpty(message = "Escolha ao menos um personagem")
        @Size(max = 100, message = "No máximo 100 personagens por vez")
        List<@NotNull Long> fichaIds
) {}
