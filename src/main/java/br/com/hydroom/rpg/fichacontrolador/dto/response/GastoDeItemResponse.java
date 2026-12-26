package br.com.hydroom.rpg.fichacontrolador.dto.response;

/** {@code restante} zero: a linha saiu da mochila. {@code movimentoId} serve para desfazer. */
public record GastoDeItemResponse(Long movimentoId, Long itemId, String nome, int restante) {
}
