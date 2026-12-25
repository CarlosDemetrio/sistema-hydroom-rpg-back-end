package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Na simulação, {@code lancamento} vem nulo. */
public record CorrecaoXpResponse(long xp, int nivelAntes, int nivelDepois, List<String> avisos,
                                 XpLancamentoResponse lancamento, boolean recuperou) {}
