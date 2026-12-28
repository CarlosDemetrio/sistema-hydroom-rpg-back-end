package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Map;

/** {@code usaDanoPorMembro} repete {@code partes.DANO_MEMBRO}: é o nome que a Sessão já lê. */
public record RegrasJogoResponse(boolean usaDanoPorMembro, boolean danoMembroAfetaVidaTotal,
                                 Map<ParteDoJogo, Boolean> partes,
                                 ModoCustoVantagem modoCustoVantagem,
                                 /* Os ids que valem; nulo se o jogo não tem escolha nem a sigla */
                                 Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                 boolean subirNivelRecupera, int dadoTeste,
                                 EvolucaoCompanheiro evolucaoCompanheiro,
                                 /* Nulo é sem limite */
                                 Integer limiteCompanheiros,
                                 boolean entradaComAprovacao,
                                 boolean danoExcedenteContinua,
                                 EntregaHabilidade entregaHabilidade,
                                 boolean jogadoresPassamItens,
                                 boolean renascidoCumpreNivelDoItem,
                                 int vidaInicial) {
}
