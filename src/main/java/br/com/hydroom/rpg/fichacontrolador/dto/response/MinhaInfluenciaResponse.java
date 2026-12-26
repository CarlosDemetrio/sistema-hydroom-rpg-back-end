package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** O que o jogador vê: o nível e o que ele significa, sem ações nem motivos. */
public record MinhaInfluenciaResponse(Long fichaId, String nome, int nivel, String faixa,
                                      String significado, List<String> privilegios) {
}
