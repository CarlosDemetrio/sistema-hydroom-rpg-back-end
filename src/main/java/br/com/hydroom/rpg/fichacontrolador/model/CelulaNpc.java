package br.com.hydroom.rpg.fichacontrolador.model;

/** O que o Mestre mudou numa célula da tabela de NPC. Número nulo é o padrão. */
public record CelulaNpc(int renascimentos, int ascensoes, int nivel, Integer atributos, Integer gloria) {
}
