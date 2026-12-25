package br.com.hydroom.rpg.fichacontrolador.dto.request;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** Quantia de dinheiro: casa decimal é recusada (400) em vez de cortada. */
public class QuantiaInteira extends ValueDeserializer<Long> {

    @Override
    public Long deserialize(JsonParser parser, DeserializationContext contexto) {
        if (parser.currentToken() == JsonToken.VALUE_NUMBER_FLOAT) {
            return contexto.reportInputMismatch(Long.class, "Quantia não tem casa decimal");
        }
        return contexto.readValue(parser, Long.class);
    }
}
