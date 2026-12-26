package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateCompanheiroModeloConfigRequest(
    @NotNull(message = "Jogo é obrigatório")
    Long jogoId,

    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 40, message = "Nome deve ter no máximo 40 caracteres")
    String nome,

    @Size(max = 500, message = "Descrição deve ter no máximo 500 caracteres")
    String descricao,

    @NotNull(message = "Ordem de exibição é obrigatória")
    Integer ordemExibicao,

    List<@Valid @NotNull CompanheiroModeloAtributoRequest> valoresAtributo
) {}
