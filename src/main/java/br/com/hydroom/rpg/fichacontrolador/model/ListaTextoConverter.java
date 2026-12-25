package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;

/** Lista de textos numa coluna só, um por linha. Lista vazia grava nulo. */
@Converter
public class ListaTextoConverter implements AttributeConverter<List<String>, String> {

    @Override
    public String convertToDatabaseColumn(List<String> lista) {
        return lista == null || lista.isEmpty() ? null : String.join("\n", lista);
    }

    @Override
    public List<String> convertToEntityAttribute(String texto) {
        return texto == null || texto.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(texto.split("\n")));
    }
}
