package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;

public record UsarProspeccaoRequest(
        @NotNull Long dadoProspeccaoConfigId,
        /** Gasta para anular um erro crítico: só quem ascendeu, com o dado da etapa. */
        Boolean anulaErro
) {
    public UsarProspeccaoRequest(Long dadoProspeccaoConfigId) {
        this(dadoProspeccaoConfigId, null);
    }
}
