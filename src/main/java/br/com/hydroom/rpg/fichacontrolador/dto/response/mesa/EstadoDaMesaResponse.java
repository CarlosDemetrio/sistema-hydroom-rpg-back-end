package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

/** Jogador e Mestre têm records separados: o do jogador não tem onde pôr o que é só do Mestre. */
public sealed interface EstadoDaMesaResponse permits MesaDoJogadorResponse, MesaDoMestreResponse {
}
