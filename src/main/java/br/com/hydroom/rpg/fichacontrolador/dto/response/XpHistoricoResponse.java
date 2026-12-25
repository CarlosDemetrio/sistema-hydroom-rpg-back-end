package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** {@code xpSemRegistro} é o XP que veio de antes do histórico ou de uma cópia de ficha. */
public record XpHistoricoResponse(long xp, int nivel, long xpSemRegistro, List<XpLancamentoResponse> lancamentos) {}
