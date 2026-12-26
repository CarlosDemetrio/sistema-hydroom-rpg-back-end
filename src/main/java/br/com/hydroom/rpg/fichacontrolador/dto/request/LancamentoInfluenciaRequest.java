package br.com.hydroom.rpg.fichacontrolador.dto.request;

import java.util.List;

/** Correção de um lançamento. Nulo mantém. */
public record LancamentoInfluenciaRequest(List<String> acoes, Boolean participou) {
}
