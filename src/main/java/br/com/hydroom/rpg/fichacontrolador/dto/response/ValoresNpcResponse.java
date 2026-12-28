package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Valores sugeridos para um NPC. Não cria nem altera ficha. */
public record ValoresNpcResponse(Long xpNecessaria, boolean segueTabela, Long atributoVidaId,
                                 List<Atributo> atributos, List<Gloria> gloria,
                                 PontosDaFichaResponse pontos,
                                 /* Vida inicial do jogo e a ameaça do NPC: nível mais as etapas */
                                 Integer vidaInicial, Integer ameaca) {

    public record Atributo(Long atributoConfigId, int valor) {
    }

    public record Gloria(Long bonusConfigId, int valor) {
    }
}
