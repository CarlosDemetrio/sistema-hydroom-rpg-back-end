package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;

import java.util.List;

/** Acima de {@code aPartirDe} % do limite de carga, os números listados caem. */
public record FaixaCarga(int aPartirDe, List<Penalidade> penalidades) {

    /** {@code valor} é quanto cai, sempre positivo. {@code alvoConfigId} é nulo em vida, essência e ameaça. */
    public record Penalidade(AlvoEfeito alvo, Long alvoConfigId, int valor) {
    }
}
