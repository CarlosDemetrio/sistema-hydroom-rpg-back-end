package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.math.BigDecimal;
import java.util.List;

/** Um item do catálogo padrão visto a partir do jogo: o que ele é e o que aconteceria ao trazê-lo. */
public record ItemDoPadraoResponse(
    String nome,
    String tipo,
    String raridade,
    String descricao,
    String icone,
    BigDecimal peso,
    /** Na moeda dos preços do jogo; nulo sem moeda ou em item sem preço. */
    Integer preco,
    String moeda,
    Situacao situacao,
    List<String> avisos
) {
    public enum Situacao { NOVO, JA_EXISTE, APAGADO }
}
