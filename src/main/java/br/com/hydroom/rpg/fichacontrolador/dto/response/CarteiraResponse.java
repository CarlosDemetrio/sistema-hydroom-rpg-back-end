package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record CarteiraResponse(List<Moeda> moedas, boolean podeEditar) {

    public record Moeda(Long moedaId, String nome, String cor, Long relacao, Long valorBase,
                        boolean precoCatalogo, long quantidade) {}
}
