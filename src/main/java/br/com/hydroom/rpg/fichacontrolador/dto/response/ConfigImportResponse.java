package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Só vem quando a importação tem algo a dizer ao Mestre. */
public record ConfigImportResponse(List<String> avisos) {
}
