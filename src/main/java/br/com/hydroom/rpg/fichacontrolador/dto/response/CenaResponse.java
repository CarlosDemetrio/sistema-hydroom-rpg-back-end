package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record CenaResponse(List<Npc> npcs, List<Grupo> grupos) {

    /** Só quem está em cena, por nome. dePe: ficha ATIVA com vida acima de zero. */
    public record Npc(Long fichaId, String nome, int vidaAtual, int vidaTotal, boolean dePe) {}

    /** Todos os grupos do jogo, por nome; fichaIds só com NPCs que ainda existem. */
    public record Grupo(Long id, String nome, String cor, boolean emCena, List<Long> fichaIds) {}
}
