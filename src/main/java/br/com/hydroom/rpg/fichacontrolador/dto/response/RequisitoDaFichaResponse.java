package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Um grupo de condições de uma aptidão, conferido contra a ficha: basta uma alternativa. */
public record RequisitoDaFichaResponse(List<Alternativa> alternativas) {

    public record Alternativa(String texto, Integer tem, boolean atendido, Long aptidaoConfigId, Integer minimo) {}
}
