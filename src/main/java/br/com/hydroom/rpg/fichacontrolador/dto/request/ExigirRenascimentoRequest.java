package br.com.hydroom.rpg.fichacontrolador.dto.request;

import java.util.List;

/** Só grava com {@code simular} falso dito com todas as letras; sem ele, apenas mostra. */
public record ExigirRenascimentoRequest(Boolean simular, List<Long> vantagemIds) {}
