package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

/** A coluna é nula na chamada de aptidão ou de bônus. */
@Converter
public class DadosLivresConverter implements AttributeConverter<DadosLivres, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(DadosLivres livre) {
        return livre == null ? null : JSON.writeValueAsString(livre);
    }

    @Override
    public DadosLivres convertToEntityAttribute(String coluna) {
        return coluna == null ? null : JSON.readValue(coluna, DadosLivres.class);
    }
}
