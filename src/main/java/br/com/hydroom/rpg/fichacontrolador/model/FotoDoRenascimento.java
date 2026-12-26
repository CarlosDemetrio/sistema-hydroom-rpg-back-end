package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;

/** O que o ato mudou nos atributos e em Outros, para poder ser desfeito. */
public record FotoDoRenascimento(List<Atributo> atributos, List<Outros> outros) {

    /** Base e nível de antes. */
    public record Atributo(Long atributoConfigId, int base, int nivel) {
    }

    /** O que se ganhou em Outros: num atributo ou num bônus. */
    public record Outros(Long atributoConfigId, Long bonusConfigId, int valor) {
    }
}
