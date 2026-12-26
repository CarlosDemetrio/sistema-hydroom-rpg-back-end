package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record GrupoNpcRequest(@NotBlank @Size(max = 50) String nome,
                              @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}") String cor,
                              @NotNull @Size(max = 100) List<@NotNull Long> fichaIds) {}
