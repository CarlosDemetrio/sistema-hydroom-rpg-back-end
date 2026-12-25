package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO para adicionar bônus de AptidaoConfig a uma classe de personagem.
 *
 * @param aptidaoId ID do AptidaoConfig
 * @param bonus     Bônus fixo na aptidão (negativo é penalidade)
 */
public record ClasseAptidaoBonusRequest(
    @NotNull(message = "Escolha a aptidão")
    Long aptidaoId,

    @NotNull(message = "Bônus é obrigatório")
    Integer bonus
) {}
