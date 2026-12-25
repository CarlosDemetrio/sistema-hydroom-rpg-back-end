package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** Etapas em JSON numa coluna só. Nulo é a escada padrão; {@code []} é nenhuma etapa. */
@Converter
public class EtapasRenascimentoConverter implements AttributeConverter<List<EtapaRenascimento>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<EtapaRenascimento> etapas) {
        return etapas == null ? null : JSON.writeValueAsString(etapas);
    }

    @Override
    public List<EtapaRenascimento> convertToEntityAttribute(String coluna) {
        return coluna == null || coluna.isBlank()
                ? null
                : JSON.readValue(coluna, new TypeReference<List<EtapaRenascimento>>() { });
    }
}
