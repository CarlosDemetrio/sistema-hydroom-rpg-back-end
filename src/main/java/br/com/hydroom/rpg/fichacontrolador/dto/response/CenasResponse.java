package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record CenasResponse(List<Cena> cenas) {

    /** Na ordem do jogo; fichaIds só com fichas que ainda existem. */
    public record Cena(Long id, String nome, List<Long> fichaIds) {}
}
