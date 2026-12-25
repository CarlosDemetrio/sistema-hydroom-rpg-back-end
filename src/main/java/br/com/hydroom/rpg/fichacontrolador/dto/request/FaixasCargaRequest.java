package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** A lista inteira: o que não vier deixa de existir. */
public record FaixasCargaRequest(@NotNull @Size(max = 20) List<@Valid @NotNull Faixa> faixas) {

    public record Faixa(
            @NotNull @Min(100) @Max(1000) Integer aPartirDe,
            @NotEmpty @Size(max = 20) List<@Valid @NotNull Penalidade> penalidades) {
    }

    public record Penalidade(
            @NotNull AlvoEfeito alvo,
            Long alvoConfigId,
            @NotNull @Min(1) @Max(999) Integer valor) {
    }
}
