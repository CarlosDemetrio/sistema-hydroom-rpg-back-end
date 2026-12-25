package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Map;

/** Só muda o que veio. */
public record AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                         ModoCustoVantagem modoCustoVantagem,
                                         Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId) {

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal) {
        this(partes, danoMembroAfetaVidaTotal, null, null, null, null);
    }
}
