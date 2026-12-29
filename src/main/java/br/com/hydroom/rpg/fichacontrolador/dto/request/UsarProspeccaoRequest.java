package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsarProspeccaoRequest(
        @NotNull Long dadoProspeccaoConfigId,
        /** Gasta para anular um erro crítico: só quem ascendeu, com o dado da etapa. */
        Boolean anulaErro,
        /** Para que o dado foi usado. */
        @Size(max = 100, message = "Motivo deve ter no máximo 100 caracteres") String motivo
) {
    public UsarProspeccaoRequest(Long dadoProspeccaoConfigId) {
        this(dadoProspeccaoConfigId, null, null);
    }

    public UsarProspeccaoRequest(Long dadoProspeccaoConfigId, Boolean anulaErro) {
        this(dadoProspeccaoConfigId, anulaErro, null);
    }
}
