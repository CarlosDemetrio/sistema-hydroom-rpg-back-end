package br.com.hydroom.rpg.fichacontrolador.model;

/** Um degrau. {@code dadoId} nulo: etapa sem dado. {@code maximo} de prospecções por sessão: nulo é o número de faces; não vale em ascensão. */
public record EtapaRenascimento(Long dadoId, Integer maximo) {
}
