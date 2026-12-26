package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

/** Regras da luta em JSON numa coluna só. Nulo é o padrão. */
@Converter
public class ConfigConflitoConverter implements AttributeConverter<ConfigConflito, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(ConfigConflito config) {
        return config == null ? null : JSON.writeValueAsString(config);
    }

    @Override
    public ConfigConflito convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank() ? null : JSON.readValue(coluna, ConfigConflito.class);
    }
}
