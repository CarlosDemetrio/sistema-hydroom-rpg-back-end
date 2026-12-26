package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Converter
public class ParticipantesConflitoConverter implements AttributeConverter<List<ParticipanteConflito>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<ParticipanteConflito> lista) {
        return JSON.writeValueAsString(lista);
    }

    @Override
    public List<ParticipanteConflito> convertToEntityAttribute(String coluna) {
        return JSON.readValue(coluna, new TypeReference<List<ParticipanteConflito>>() {});
    }
}
