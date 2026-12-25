package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

/** Faixas de peso em JSON numa coluna só. Nulo é nenhuma faixa. */
@Converter
public class FaixasCargaConverter implements AttributeConverter<List<FaixaCarga>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<FaixaCarga> faixas) {
        return faixas == null || faixas.isEmpty() ? null : JSON.writeValueAsString(faixas);
    }

    @Override
    public List<FaixaCarga> convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank()
                ? new ArrayList<>()
                : JSON.readValue(coluna, new TypeReference<List<FaixaCarga>>() { });
    }
}
