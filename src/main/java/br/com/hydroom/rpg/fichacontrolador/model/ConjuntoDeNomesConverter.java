package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Conjunto de nomes numa coluna só, separados por vírgula. Nulo é conjunto vazio. */
@Converter
public class ConjuntoDeNomesConverter implements AttributeConverter<Set<String>, String> {

    @Override
    public String convertToDatabaseColumn(Set<String> nomes) {
        return nomes == null || nomes.isEmpty() ? null : String.join(",", nomes);
    }

    @Override
    public Set<String> convertToEntityAttribute(String coluna) {
        if (coluna == null || coluna.isBlank()) {
            return new LinkedHashSet<>();
        }
        return Arrays.stream(coluna.split(","))
                .map(String::trim)
                .filter(nome -> !nome.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
