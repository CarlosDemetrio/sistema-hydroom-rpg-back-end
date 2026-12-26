package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record NpcsEmCenaRequest(@NotNull @Size(min = 1, max = 200) List<@NotNull Long> fichaIds,
                                @NotNull Boolean emCena) {}
