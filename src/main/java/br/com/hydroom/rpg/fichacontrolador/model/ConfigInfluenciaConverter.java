package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

/** Regras de Influência em JSON numa coluna só. Nulo é o padrão. */
@Converter
public class ConfigInfluenciaConverter implements AttributeConverter<ConfigInfluencia, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(ConfigInfluencia config) {
        return config == null ? null : JSON.writeValueAsString(config);
    }

    @Override
    public ConfigInfluencia convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank() ? null : JSON.readValue(coluna, ConfigInfluencia.class);
    }
}
