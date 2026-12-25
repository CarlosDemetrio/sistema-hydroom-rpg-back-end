package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoLancamentoXp;

import java.time.LocalDateTime;

public record XpLancamentoResponse(Long id, TipoLancamentoXp tipo, long xp, long totalDepois, int nivelAntes,
                                   int nivelDepois, String motivo, String autorNome, LocalDateTime criadoEm,
                                   Long corrigeId, boolean corrigido) {}
