package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NomeDeCenaRequest(@NotBlank @Size(max = 50) String nome) {}
