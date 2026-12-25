package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;

import java.time.LocalDateTime;

/** Uma linha do extrato; a troca e o movimento de várias moedas repetem o {@code movimentoId}. */
public record ExtratoResponse(String movimentoId, TipoMovimentoMoeda tipo, String moedaNome, long delta,
                              long saldoDepois, String motivo, String autor, LocalDateTime criadoEm) {}
