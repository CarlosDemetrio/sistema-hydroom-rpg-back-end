package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record KitConfigRequest(
    @NotNull Long jogoId,
    @NotBlank @Size(max = 100) String nome,
    @Size(max = 500) String descricao,
    @Size(max = 80) @Pattern(regexp = "^[a-z0-9-]+/[a-z0-9-]+$", message = "Ícone inválido") String icone,
    @Min(1) Integer ordemExibicao,
    @NotEmpty @Size(max = 40) List<@NotNull @Valid KitItemRequest> pecas
) {}
