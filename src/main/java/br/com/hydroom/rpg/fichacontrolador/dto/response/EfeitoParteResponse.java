package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

/** O que muda ao desligar a parte. Em HABILIDADES o número é o de habilidades cadastradas. */
public record EfeitoParteResponse(ParteDoJogo parte, long personagens, String mensagem) {
}
