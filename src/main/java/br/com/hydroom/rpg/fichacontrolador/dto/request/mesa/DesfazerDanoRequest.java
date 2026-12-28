package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record DesfazerDanoRequest(@NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String acaoId) {
}
