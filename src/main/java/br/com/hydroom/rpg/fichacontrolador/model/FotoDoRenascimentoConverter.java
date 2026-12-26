package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Converter
public class FotoDoRenascimentoConverter implements AttributeConverter<FotoDoRenascimento, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(FotoDoRenascimento foto) {
        return foto == null ? null : JSON.writeValueAsString(foto);
    }

    @Override
    public FotoDoRenascimento convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank()
                ? new FotoDoRenascimento(List.of(), List.of())
                : JSON.readValue(coluna, FotoDoRenascimento.class);
    }
}
