package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Um número que a condição muda. */
public record EfeitoCondicaoRequest(
        @NotNull(message = "Escolha o que o efeito muda")
        AlvoEfeito alvo,

        /** Obrigatório em atributo, aptidão e bônus; ignorado nos outros. */
        Long alvoConfigId,

        @NotNull(message = "Informe o valor do efeito")
        @Min(value = -999, message = "O valor vai de -999 a 999")
        @Max(value = 999, message = "O valor vai de -999 a 999")
        Integer valor
) {}
