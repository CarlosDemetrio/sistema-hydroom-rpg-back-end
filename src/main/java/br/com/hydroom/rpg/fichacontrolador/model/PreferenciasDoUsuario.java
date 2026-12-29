package br.com.hydroom.rpg.fichacontrolador.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Escolhas de aparência da conta. Campo nulo: a pessoa nunca escolheu. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PreferenciasDoUsuario(String tema, String aparencia, DadoEscolhido dado) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DadoEscolhido(String modelo, String corDado, String corNumero) {}
}
