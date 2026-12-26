package br.com.hydroom.rpg.fichacontrolador.dto.defaults;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar;

/** Badalar que vem de fábrica num jogo novo. */
public record BadalarConfigDTO(String nome, TipoBadalar tipo, Integer custoAtivacao, Integer custoTurno,
                               String descricao, String bonusUsados, String bonusConcedido, String efeitoEscala,
                               String contramedida, String treino) {
}
