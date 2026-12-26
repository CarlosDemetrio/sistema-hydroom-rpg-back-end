package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ItensDoPadraoRequest(@NotEmpty @Size(max = 200) List<@NotBlank String> nomes) {
}
