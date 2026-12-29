package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;

public record AptidaoFavoritaRequest(@NotNull(message = "Diga se a aptidão é favorita") Boolean favorita) {}
