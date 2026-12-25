package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PublicarAvisoRequest(
        @NotBlank(message = ValidationMessages.Mural.TITULO_OBRIGATORIO)
        @Size(max = ValidationMessages.Limites.AVISO_TITULO_MAX, message = ValidationMessages.Mural.TITULO_TAMANHO)
        String titulo,

        @NotBlank(message = ValidationMessages.Mural.CONTEUDO_OBRIGATORIO)
        @Size(max = ValidationMessages.Limites.AVISO_CONTEUDO_MAX, message = ValidationMessages.Mural.CONTEUDO_TAMANHO)
        String conteudo,

        Boolean fixado
) {}
