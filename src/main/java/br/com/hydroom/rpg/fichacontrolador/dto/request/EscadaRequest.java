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
        Boolean voltarAoPadrao,
        /** Nulo: fica como está. */
        @Min(0) @Max(999) Integer gloriaPorCiclo,
        @Min(0) @Max(999) Integer gloriaParaAscender,
        Boolean ganhaCom20,
        Boolean perdeNoFim,
        /** O que se ganha ao renascer. Nulo: fica como está; 0: não ganha. */
        @Min(0) @Max(100) Integer renascerDadoBase,
        @Min(0) @Max(999) Integer renascerPontosVantagem,
        @Min(0) @Max(999) Integer renascerPontosOutros) {

    public EscadaRequest(List<Etapa> renascimento, List<Etapa> ascensao, Boolean voltarAoPadrao) {
        this(renascimento, ascensao, voltarAoPadrao, null, null);
    }

    public EscadaRequest(List<Etapa> renascimento, List<Etapa> ascensao, Boolean voltarAoPadrao,
                         Integer gloriaPorCiclo, Integer gloriaParaAscender) {
        this(renascimento, ascensao, voltarAoPadrao, gloriaPorCiclo, gloriaParaAscender, null, null);
    }

    public EscadaRequest(List<Etapa> renascimento, List<Etapa> ascensao, Boolean voltarAoPadrao,
                         Integer gloriaPorCiclo, Integer gloriaParaAscender,
                         Boolean ganhaCom20, Boolean perdeNoFim) {
        this(renascimento, ascensao, voltarAoPadrao, gloriaPorCiclo, gloriaParaAscender, ganhaCom20, perdeNoFim,
                null, null, null);
    }

    public record Etapa(Long dadoId, @Min(0) @Max(100) Integer maximo) {
    }
}
