package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request para duplicar um jogo.
 */
public record DuplicarJogoRequest(
        @NotBlank
        @Size(min = ValidationMessages.Limites.JOGO_NOME_MIN,
              max = ValidationMessages.Limites.JOGO_NOME_MAX,
              message = ValidationMessages.Jogo.NOME_TAMANHO)
        String novoNome
) {}
