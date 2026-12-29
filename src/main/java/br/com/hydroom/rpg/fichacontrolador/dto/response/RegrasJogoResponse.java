package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import com.fasterxml.jackson.annotation.JsonInclude;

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
                                 boolean jogadorRedistribuiPontos,
                                 ModoPegarItem modoPegarItem,
                                 boolean jogadorSomaDinheiro,
                                 boolean jogadorCuraTudo,
                                 boolean jogadorVeItensDoMestre,
                                 boolean numeroSorteTravado,
                                 /* Só no GET das regras, e com a mesa online ligada */
                                 @JsonInclude(JsonInclude.Include.NON_NULL) Boolean mesaAberta) {

    public RegrasJogoResponse comMesa(Boolean aberta) {
        return new RegrasJogoResponse(usaDanoPorMembro, danoMembroAfetaVidaTotal, partes, modoCustoVantagem,
                atributoVidaId, atributoEssenciaId, atributoCargaId, subirNivelRecupera, dadoTeste,
                evolucaoCompanheiro, limiteCompanheiros, entradaComAprovacao, danoExcedenteContinua,
                entregaHabilidade, jogadoresPassamItens, renascidoCumpreNivelDoItem,
                jogadorRedistribuiPontos, modoPegarItem, jogadorSomaDinheiro, jogadorCuraTudo,
                jogadorVeItensDoMestre, numeroSorteTravado, aberta);
    }
}
