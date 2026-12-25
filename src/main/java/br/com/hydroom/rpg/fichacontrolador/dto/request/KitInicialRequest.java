package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** O estado inteiro do kit; campo nulo mantém o que está. */
public record KitInicialRequest(
        Boolean pular,
        List<@NotNull @Valid ItemDoKit> escolhas,
        List<@NotNull @Valid ItemDoKit> equipados
) {
    /** Uma linha do kit: o id é o do equipamento inicial da classe ou da raça. */
    public record ItemDoKit(@NotNull OrigemKit origem, @NotNull Long equipamentoId) {}
}
