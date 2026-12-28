package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Novo valor por nível de um bônus de classe. */
public record ValorPorNivelRequest(@NotNull BigDecimal valorPorNivel) {}
