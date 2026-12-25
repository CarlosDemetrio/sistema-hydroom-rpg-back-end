package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.validation.constraints.*;

import java.util.List;

public record AplicarCondicaoEmLoteRequest(
        @NotEmpty(message = ValidationMessages.Condicao.PERSONAGENS_OBRIGATORIOS)
        @Size(max = 50, message = ValidationMessages.Condicao.LOTE_MAXIMO)
        List<@NotNull Long> fichaIds,

        @NotNull(message = ValidationMessages.Condicao.OBRIGATORIA)
        Long condicaoId,

        DuracaoCondicao duracaoTipo,

        @Min(value = 1, message = ValidationMessages.Condicao.RODADAS_FAIXA)
        @Max(value = 99, message = ValidationMessages.Condicao.RODADAS_FAIXA)
        Integer rodadas
) {}
