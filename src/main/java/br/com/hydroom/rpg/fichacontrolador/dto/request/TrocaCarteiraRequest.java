package br.com.hydroom.rpg.fichacontrolador.dto.request;

import tools.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.*;

/** {@code quantidade} é quanto sai da moeda de origem. */
public record TrocaCarteiraRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String id,
        @NotNull Long deMoedaId,
        @NotNull Long paraMoedaId,
        @JsonDeserialize(using = QuantiaInteira.class) @NotNull @Positive Long quantidade
) {}
