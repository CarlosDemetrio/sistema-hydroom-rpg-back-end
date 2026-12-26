package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record SessaoDoJogoResponse(long atual, boolean perdeNoFim, Ultima ultima, List<Sobra> sobras,
        /** Há personagem em jogo (não NPC nem companheiro) com renascimento ou ascensão. */
        boolean temRenascido) {

    public record Ultima(Long id, LocalDateTime criadoEm) {
    }

    public record Sobra(Long fichaId, String nome, String dadoNome, int quantidade) {
    }
}
