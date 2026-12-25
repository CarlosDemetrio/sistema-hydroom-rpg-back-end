package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.Pattern;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.List;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO para atualizar uma aptidão existente.
 * Campos null não serão atualizados.
 *
 * @param tipoAptidaoId ID do tipo de aptidão
 * @param nome Nome da aptidão
 * @param descricao Descrição da aptidão
 * @param ordemExibicao Ordem de exibição na interface
 */
public record UpdateAptidaoRequest(
    Long tipoAptidaoId,

    @Size(max = 50, message = "Nome deve ter no máximo 50 caracteres")
    @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,

    @Size(max = 500, message = "Descrição deve ter no máximo 500 caracteres")
    String descricao,

    Integer ordemExibicao,

    /** Ausente ou nulo mantém; lista vazia limpa; lista troca tudo. */
    @Size(max = 30, message = "Use no máximo 30 condições.")
    List<@NotNull @Valid AptidaoRequisitoRequest> requisitos
) {}
