package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.FormaDePegar;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request para adicionar um item de catálogo ao inventário de uma ficha.
 */
public record FichaItemAdicionarRequest(
        @NotNull Long itemConfigId,
        @Min(1) Integer quantidade,
        @Size(max = 500) String notas,
        Boolean forcarAdicao,
        /** Sem forma é GANHEI. */
        FormaDePegar forma,
        /** Número da compra: repetir o mesmo não cobra duas vezes. */
        @Size(max = 40) String compraId
) {
    public FichaItemAdicionarRequest {
        if (quantidade == null) quantidade = 1;
        if (forcarAdicao == null) forcarAdicao = false;
    }

    public FichaItemAdicionarRequest(Long itemConfigId, Integer quantidade, String notas, Boolean forcarAdicao) {
        this(itemConfigId, quantidade, notas, forcarAdicao, null, null);
    }
}
