package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;

/** Efeito com sinal que vale enquanto existir. {@code alvoConfigId} é nulo em vida, essência e ameaça. */
public record EfeitoTemporario(AlvoEfeito alvo, Long alvoConfigId, int valor, TipoOrigem origem, String nome) {
}
