package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DanoRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String acaoId,
        @NotNull Long fichaId,
        @NotNull @Min(1) @Max(100000) Integer valor,
        Long membroId,
        @Size(max = 36) String jogadaId) {
}
