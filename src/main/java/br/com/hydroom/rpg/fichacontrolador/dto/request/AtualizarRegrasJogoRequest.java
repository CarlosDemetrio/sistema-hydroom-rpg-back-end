package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Map;

/** Só muda o que veio. */
public record AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                         ModoCustoVantagem modoCustoVantagem) {

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal) {
        this(partes, danoMembroAfetaVidaTotal, null);
    }
}
