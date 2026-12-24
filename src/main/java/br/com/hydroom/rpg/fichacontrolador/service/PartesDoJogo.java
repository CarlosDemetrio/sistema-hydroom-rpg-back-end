package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Set;

/** Retrato das partes de um jogo. */
public record PartesDoJogo(Set<ParteDoJogo> desligadas, boolean danoMembroAfetaVidaTotal) {

    public static final PartesDoJogo TUDO = new PartesDoJogo(Set.of(), true);

    public boolean ligada(ParteDoJogo parte) {
        return !desligadas.contains(parte);
    }
}
