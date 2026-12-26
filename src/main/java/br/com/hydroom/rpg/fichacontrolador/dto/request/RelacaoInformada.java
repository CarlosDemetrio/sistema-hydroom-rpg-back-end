package br.com.hydroom.rpg.fichacontrolador.dto.request;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

import java.util.Optional;

/** Separa o campo ausente ({@code null}: não mexer) do nulo explícito (vazio: apagar). */
public class RelacaoInformada extends ValueDeserializer<Optional<Long>> {

    private final QuantiaInteira quantia = new QuantiaInteira();

    @Override
    public Optional<Long> deserialize(JsonParser parser, DeserializationContext contexto) {
        return Optional.ofNullable(quantia.deserialize(parser, contexto));
    }

    @Override
    public Object getNullValue(DeserializationContext contexto) {
        return Optional.empty();
    }

    @Override
    public Object getAbsentValue(DeserializationContext contexto) {
        return null;
    }
}
