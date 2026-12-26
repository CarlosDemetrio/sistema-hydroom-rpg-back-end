package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import java.util.ArrayList;
import java.util.List;

/** As ações marcadas num lançamento, como eram no dia. */
@Converter
public class AcoesInfluenciaConverter implements AttributeConverter<List<ConfigInfluencia.Acao>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<ConfigInfluencia.Acao> acoes) {
        return JSON.writeValueAsString(acoes == null ? List.of() : acoes);
    }

    @Override
    public List<ConfigInfluencia.Acao> convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank()
                ? new ArrayList<>()
                : JSON.readValue(coluna, new TypeReference<List<ConfigInfluencia.Acao>>() { });
    }
}
