package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriarTituloRequest(
        @NotBlank(message = "Nome do título é obrigatório")
        @Size(max = 100, message = "Nome do título deve ter no máximo 100 caracteres")
        String nome,

        @Size(max = 500, message = "Descrição do título deve ter no máximo 500 caracteres")
        String descricao
) {}
