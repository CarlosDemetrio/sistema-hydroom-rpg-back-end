package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** O que o Mestre dá a um exemplar; quais campos valem depende do tipo. */
public record FichaItemDadivaRequest(
    @NotNull TipoItemEfeito tipo,
    Long vantagemAlvoId,
    Integer vantagemNivel,
    Long condicaoAlvoId,
    Long habilidadeAlvoId,
    @Size(max = 100) String habilidadeNome,
    @Size(max = 500) String habilidadeDano,
    @Size(max = 1000) String habilidadeDescricao,
    Integer habilidadeCusto
) implements PedidoDeDadiva {
}
