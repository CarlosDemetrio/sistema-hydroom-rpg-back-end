package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoItem;

import java.time.LocalDateTime;

/** {@code outraFichaNome} é nulo no gasto e quando o jogador não pode saber quem é o NPC. */
public record MovimentoDeItemResponse(Long id, TipoMovimentoItem tipo, Long itemId, String itemNome,
                                      int quantidade, String outraFichaNome, String quem,
                                      LocalDateTime quando, boolean desfeito) {
}
