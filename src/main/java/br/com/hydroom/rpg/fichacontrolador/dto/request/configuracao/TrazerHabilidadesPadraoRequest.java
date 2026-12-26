package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TrazerHabilidadesPadraoRequest(@NotEmpty List<@NotNull Long> classeIds) {}
