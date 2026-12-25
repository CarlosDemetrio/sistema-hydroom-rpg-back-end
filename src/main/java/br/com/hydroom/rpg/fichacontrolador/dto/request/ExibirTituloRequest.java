package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoTitulo;

/** Os dois nulos ({@code {}}) para não exibir nenhum. */
public record ExibirTituloRequest(TipoTitulo tipo, Long id) {}
