package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code chave} é gerada no aparelho: repetir o pedido não soma de novo. */
public record GanharComVinteRequest(@NotBlank @Size(max = 40) String chave) {
}
