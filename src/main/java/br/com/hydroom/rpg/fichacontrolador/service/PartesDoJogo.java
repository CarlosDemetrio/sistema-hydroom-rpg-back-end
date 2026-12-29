package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Set;

/** Retrato das partes de um jogo. {@code TUDO} é o jogo sem nenhuma escolha gravada. */
public record PartesDoJogo(Set<ParteDoJogo> desligadas, boolean danoMembroAfetaVidaTotal,
                           ModoCustoVantagem modoCustoVantagem, PapeisDeAtributo papeis,
                           boolean subirNivelRecupera, int dadoTeste,
                           EvolucaoCompanheiro evolucaoCompanheiro, Integer limiteCompanheiros,
                           boolean entradaComAprovacao, boolean danoExcedenteContinua,
                           EntregaHabilidade entregaHabilidade,
                           boolean jogadoresPassamItens, boolean renascidoCumpreNivelDoItem,
                           boolean jogadorRedistribuiPontos, ModoPegarItem modoPegarItem,
                           boolean jogadorSomaDinheiro, boolean jogadorCuraTudo,
                           boolean jogadorVeItensDoMestre, boolean numeroSorteTravado) {

    public static final PartesDoJogo TUDO = new PartesDoJogo(Set.of(ParteDoJogo.INFLUENCIA, ParteDoJogo.BADALARES,
            ParteDoJogo.MESA_ONLINE), true,
            ModoCustoVantagem.POR_NIVEL, PapeisDeAtributo.PELA_SIGLA, true, 20,
            EvolucaoCompanheiro.NIVEL_DO_DONO, null, false, false,
            EntregaHabilidade.JOGADOR_ADICIONA, true, true,
            true, ModoPegarItem.LIVRE, true, true, true, false);

    public boolean ligada(ParteDoJogo parte) {
        return !desligadas.contains(parte);
    }
}
