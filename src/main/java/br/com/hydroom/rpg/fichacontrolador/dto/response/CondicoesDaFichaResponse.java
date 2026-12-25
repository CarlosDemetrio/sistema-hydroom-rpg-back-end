package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record CondicoesDaFichaResponse(Long fichaId, List<FichaCondicaoResponse> condicoes) {}
