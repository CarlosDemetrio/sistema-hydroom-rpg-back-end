package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** A lista toda: o que não vier deixa de existir. */
public record DinheiroInicialRequest(@NotNull @Size(max = 100) List<@Valid @NotNull Item> itens) {

    public record Item(@NotNull Long moedaId, @NotNull @Positive @Max(1_000_000_000_000L) Long quantidade) {}
}
