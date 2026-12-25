package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Map;

/** {@code usaDanoPorMembro} repete {@code partes.DANO_MEMBRO}: é o nome que a Sessão já lê. */
public record RegrasJogoResponse(boolean usaDanoPorMembro, boolean danoMembroAfetaVidaTotal,
                                 Map<ParteDoJogo, Boolean> partes,
                                 ModoCustoVantagem modoCustoVantagem) {
}
