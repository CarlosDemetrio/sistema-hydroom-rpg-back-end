package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;

import java.util.Map;

/**
 * Uma parcela de um número da ficha. Penalidade tem valor negativo.
 *
 * <p>{@code insolitus} só é verdadeiro em VANTAGEM; {@code formula} e {@code atributos}
 * (abreviação → total usado) só vêm em FORMULA.</p>
 */
public record OrigemValorResponse(
        TipoOrigem origem,
        String nome,
        int valor,
        boolean insolitus,
        String formula,
        Map<String, Integer> atributos
) {}
