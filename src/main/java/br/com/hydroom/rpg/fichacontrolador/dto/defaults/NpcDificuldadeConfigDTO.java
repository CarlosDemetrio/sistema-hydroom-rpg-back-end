package br.com.hydroom.rpg.fichacontrolador.dto.defaults;

import br.com.hydroom.rpg.fichacontrolador.model.FocoNpc;

import java.util.Map;

/** Modelo de dificuldade de NPC de fábrica; os valores vão por sigla de atributo. */
public record NpcDificuldadeConfigDTO(String nome, FocoNpc foco, int ordemExibicao, Map<String, Integer> valores,
                                      int percentual) {
}
