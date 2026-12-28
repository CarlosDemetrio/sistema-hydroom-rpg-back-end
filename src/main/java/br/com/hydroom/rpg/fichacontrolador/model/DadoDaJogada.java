package br.com.hydroom.rpg.fichacontrolador.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Um dado rolado. O nome só vem no dado da etapa de ascensão. */
public record DadoDaJogada(int faces, int valor, @JsonInclude(JsonInclude.Include.NON_NULL) String nome) {
}
