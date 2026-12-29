package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.FormaDePegar;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FichaItemKitRequest(@NotNull Long kitId, FormaDePegar forma, @Size(max = 40) String compraId) {
}
