package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.math.BigDecimal;

/** Situação de peso de uma ficha. Limite zero é sem limite. */
public record CargaResponse(
        BigDecimal peso,
        BigDecimal limite,
        /** Falso: "Sem penalidade neste jogo." */
        boolean temFaixas,
        /** A faixa alcançada, com o que caiu; nula se nenhuma. */
        FaixaCargaResponse faixa,
        /** Quanto tirar para sair da faixa; nulo sem faixa alcançada. */
        BigDecimal aliviar) {
}
