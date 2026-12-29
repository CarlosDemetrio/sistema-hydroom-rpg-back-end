package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

/** Aparência da conta em JSON numa coluna só. Nulo é nunca escolheu. */
@Converter
public class PreferenciasDoUsuarioConverter implements AttributeConverter<PreferenciasDoUsuario, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(PreferenciasDoUsuario preferencias) {
        return preferencias == null ? null : JSON.writeValueAsString(preferencias);
    }

    @Override
    public PreferenciasDoUsuario convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank() ? null : JSON.readValue(coluna, PreferenciasDoUsuario.class);
    }
}
