package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;

/** A sessão que a tela mostrava: toque repetido não encerra duas vezes. */
public record EncerrarSessaoRequest(@NotNull Long atual) {
}
