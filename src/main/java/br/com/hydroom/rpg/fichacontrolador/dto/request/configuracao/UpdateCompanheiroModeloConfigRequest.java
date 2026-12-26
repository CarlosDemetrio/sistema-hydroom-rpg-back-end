package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Campos nulos não mudam. A lista, quando vem, substitui a anterior. */
public record UpdateCompanheiroModeloConfigRequest(
    @Size(max = 40, message = "Nome deve ter no máximo 40 caracteres")
    @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,

    @Size(max = 500, message = "Descrição deve ter no máximo 500 caracteres")
    String descricao,

    Integer ordemExibicao,

    List<@Valid @NotNull CompanheiroModeloAtributoRequest> valoresAtributo
) {}
