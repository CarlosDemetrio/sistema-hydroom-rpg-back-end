package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Lista nula: fica como está. Lista vazia: nenhuma etapa. */
public record EscadaRequest(
        @Size(max = 20) List<@NotNull @Valid Etapa> renascimento,
        @Size(max = 20) List<@NotNull @Valid Etapa> ascensao,
        /** true: volta à escada padrão, e ignora o resto. */
        Boolean voltarAoPadrao) {

    public record Etapa(Long dadoId, @Min(0) @Max(100) Integer maximo) {
    }
}
