package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

/** Um record por leitor: o do jogador não tem onde pôr o que é só do Mestre. */
public sealed interface JogadaResponse permits JogadaDoJogadorResponse, JogadaSoTotalResponse, JogadaDoMestreResponse {
}
