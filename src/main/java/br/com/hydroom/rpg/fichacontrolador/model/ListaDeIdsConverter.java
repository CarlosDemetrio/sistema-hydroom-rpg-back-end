package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Lista de ids numa coluna só, separados por vírgula. Lista vazia grava nulo. */
@Converter
public class ListaDeIdsConverter implements AttributeConverter<List<Long>, String> {

    @Override
    public String convertToDatabaseColumn(List<Long> lista) {
        return lista == null || lista.isEmpty() ? null
                : lista.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    @Override
    public List<Long> convertToEntityAttribute(String texto) {
        return texto == null || texto.isEmpty() ? new ArrayList<>()
                : Arrays.stream(texto.split(",")).map(Long::valueOf).collect(Collectors.toCollection(ArrayList::new));
    }
}
