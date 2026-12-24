package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;

import java.util.List;

/**
 * Contexto de participação do usuário em um jogo.
 * Suporta dual role: um usuário pode ser MESTRE e JOGADOR no mesmo jogo.
 */
public record JogoContextoResponse(
        Long jogoId,
        String jogoNome,
        List<RoleJogo> roles,
        StatusParticipante statusParticipacao
) {}
