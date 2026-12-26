package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.CelulaNpc;

import java.util.List;

/** Só as células enviadas mudam. {@code voltarAoPadrao} limpa tudo antes. */
public record AtualizarTabelaNpcRequest(List<CelulaNpc> celulas, Boolean voltarAoPadrao) {
}
