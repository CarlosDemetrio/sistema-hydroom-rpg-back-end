package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Map;

/** Só muda o que veio. */
public record AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal) {
}
