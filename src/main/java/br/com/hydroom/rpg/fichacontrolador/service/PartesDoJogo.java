package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.EscadaPadrao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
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
                           int vidaInicial, int ameacaPorRenascimento, int ameacaPorAscensao) {

    public static final PartesDoJogo TUDO = new PartesDoJogo(Set.of(ParteDoJogo.INFLUENCIA, ParteDoJogo.BADALARES), true,
            ModoCustoVantagem.POR_NIVEL, PapeisDeAtributo.PELA_SIGLA, true, 20,
            EvolucaoCompanheiro.NIVEL_DO_DONO, null, false, false,
            EntregaHabilidade.JOGADOR_ADICIONA, true, true,
            EscadaPadrao.VIDA_INICIAL, EscadaPadrao.AMEACA_POR_RENASCIMENTO, EscadaPadrao.AMEACA_POR_ASCENSAO);

    public boolean ligada(ParteDoJogo parte) {
        return !desligadas.contains(parte);
    }
}
