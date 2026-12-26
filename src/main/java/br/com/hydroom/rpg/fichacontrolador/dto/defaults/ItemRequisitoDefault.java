package br.com.hydroom.rpg.fichacontrolador.dto.defaults;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;

/** DTO de default para ItemRequisito. O alvo é o nome ou a sigla, como em ItemRequisito. */
public record ItemRequisitoDefault(TipoRequisito tipo, String alvo, Integer valorMinimo) {}
