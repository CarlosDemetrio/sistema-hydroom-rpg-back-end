package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Um número que a condição muda. */
public record EfeitoCondicaoRequest(
        @NotNull(message = ValidationMessages.Condicao.EFEITO_ALVO_OBRIGATORIO)
        AlvoEfeito alvo,

        /** Obrigatório em atributo, aptidão e bônus; ignorado nos outros. */
        Long alvoConfigId,

        @NotNull(message = ValidationMessages.Condicao.EFEITO_VALOR_OBRIGATORIO)
        @Min(value = -999, message = ValidationMessages.Condicao.EFEITO_VALOR_FAIXA)
        @Max(value = 999, message = ValidationMessages.Condicao.EFEITO_VALOR_FAIXA)
        Integer valor
) {}
