package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;

import java.util.List;

public record FaixaCargaResponse(int aPartirDe, List<Penalidade> penalidades) {

    public record Penalidade(AlvoEfeito alvo, Long alvoConfigId, String alvoNome, int valor) {
    }
}
