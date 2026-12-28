package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnularJogadaRequest(@NotBlank @Size(max = 200) String motivo) {
}
