package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.enums.VisibilidadeJogada;
import jakarta.validation.constraints.NotNull;

public record MostrarJogadaRequest(@NotNull VisibilidadeJogada visibilidade) {
}
