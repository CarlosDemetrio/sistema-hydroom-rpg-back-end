package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Item para reordenação em batch de configurações.
 */
public record ReordenarItemRequest(
        @NotNull Long id,
        @NotNull(message = "Ordem de exibição é obrigatória") @Min(0) Integer ordemExibicao
) {}
