package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.NotNull;

/** Novo valor de um bônus de aptidão ou de atributo. */
public record ValorBonusRequest(@NotNull Integer bonus) {}
