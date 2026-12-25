package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Sem duração no pedido, vale a da condição. */
public record AplicarCondicaoRequest(
        @NotNull(message = ValidationMessages.Condicao.OBRIGATORIA)
        Long condicaoId,

        DuracaoCondicao duracaoTipo,

        @Min(value = 1, message = ValidationMessages.Condicao.RODADAS_FAIXA)
        @Max(value = 99, message = ValidationMessages.Condicao.RODADAS_FAIXA)
        Integer rodadas
) {}
