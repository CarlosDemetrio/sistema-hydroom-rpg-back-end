package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.*;

import java.util.List;

public record AvancarRodadaRequest(
        /** Gerado no aparelho: o mesmo toque avança uma vez só. */
        @NotNull(message = ValidationMessages.Condicao.ACAO_OBRIGATORIA)
        @Pattern(regexp = "[A-Za-z0-9-]{8,24}", message = ValidationMessages.Condicao.ACAO_INVALIDA)
        String acaoId,

        @NotEmpty(message = ValidationMessages.Condicao.PERSONAGENS_OBRIGATORIOS)
        @Size(max = 100, message = ValidationMessages.Condicao.RODADA_MAXIMO)
        List<@NotNull Long> fichaIds
) {}
