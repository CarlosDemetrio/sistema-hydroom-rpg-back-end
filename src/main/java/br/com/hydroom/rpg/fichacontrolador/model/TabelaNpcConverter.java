package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

/** Células mudadas da tabela de NPC em JSON numa coluna só. Nulo é nenhuma. */
@Converter
public class TabelaNpcConverter implements AttributeConverter<List<CelulaNpc>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<CelulaNpc> celulas) {
        return celulas == null || celulas.isEmpty() ? null : JSON.writeValueAsString(celulas);
    }

    @Override
    public List<CelulaNpc> convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank()
                ? new ArrayList<>()
                : JSON.readValue(coluna, new TypeReference<List<CelulaNpc>>() { });
    }
}
