package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Várias habilidades de uma vez: da lista do jogo e próprias. */
public record HabilidadesEmLoteRequest(
        @NotNull @Size(max = 50) List<@NotNull Long> habilidadeConfigIds,
        @NotNull @Size(max = 50) List<@NotNull @Valid Propria> proprias,
        /** Tira da ficha as da lista do jogo que não vieram; as próprias nunca saem. */
        boolean soEstas) {

    public record Propria(
            @NotBlank @Size(max = 100) String nome,
            @Size(max = 500) String danoEfeito,
            @Size(max = 1000) String descricao,
            @Min(value = 0, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
            @Max(value = ValidationMessages.Limites.CUSTO_ESSENCIA_MAX, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
            Integer custoEssencia,
            boolean guardarNoJogo) {}
}
