package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** Nulo mantém; texto vazio apaga o opcional. Com peças, a lista é substituída. */
public record KitConfigUpdateRequest(
    @Size(max = 100) @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,
    @Size(max = 500) String descricao,
    @Size(max = 80) @Pattern(regexp = "(?s)\\s*|[a-z0-9-]+/[a-z0-9-]+", message = "Ícone inválido") String icone,
    @Min(1) Integer ordemExibicao,
    @Size(min = 1, max = 40) List<@NotNull @Valid KitItemRequest> pecas
) {}
