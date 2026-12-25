package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Sem duração no pedido, vale a da condição. */
public record AplicarCondicaoRequest(
        @NotNull(message = "Escolha a condição")
        Long condicaoId,

        DuracaoCondicao duracaoTipo,

        @Min(value = 1, message = "As rodadas vão de 1 a 99")
        @Max(value = 99, message = "As rodadas vão de 1 a 99")
        Integer rodadas
) {}
