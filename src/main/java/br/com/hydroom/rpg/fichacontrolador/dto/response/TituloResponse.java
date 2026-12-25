package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoTitulo;

/** Um título da ficha. {@code id} é o da FichaVantagem (cadastrado) ou o do título avulso. */
public record TituloResponse(TipoTitulo tipo, Long id, String nome, String descricao, boolean exibido) {}
