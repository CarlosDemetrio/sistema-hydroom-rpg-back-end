package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import java.util.List;

public record JogadasResponse(List<JogadaResponse> jogadas, boolean temMais) {
}
