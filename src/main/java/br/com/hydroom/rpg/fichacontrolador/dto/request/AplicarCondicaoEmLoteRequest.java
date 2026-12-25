package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.validation.constraints.*;

import java.util.List;

public record AplicarCondicaoEmLoteRequest(
        @NotEmpty(message = "Escolha ao menos um personagem")
        @Size(max = 50, message = "No máximo 50 personagens por vez")
        List<@NotNull Long> fichaIds,

        @NotNull(message = "Escolha a condição")
        Long condicaoId,

        DuracaoCondicao duracaoTipo,

        @Min(value = 1, message = "As rodadas vão de 1 a 99")
        @Max(value = 99, message = "As rodadas vão de 1 a 99")
        Integer rodadas
) {}
