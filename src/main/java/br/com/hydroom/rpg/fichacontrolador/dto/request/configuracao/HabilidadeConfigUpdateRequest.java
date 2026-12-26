package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import java.util.List;
import jakarta.validation.constraints.Max;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import jakarta.validation.constraints.*;

/**
 * Request DTO para atualização parcial de habilidade.
 * Todos os campos são opcionais — apenas os não-nulos serão atualizados.
 */
public record HabilidadeConfigUpdateRequest(
    @Size(max = 100) @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,
    @Size(max = 1000) String descricao,
    @Size(max = 500) String danoEfeito,
    @Min(0) Integer ordemExibicao,
    @Min(value = 0, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
    @Max(value = ValidationMessages.Limites.CUSTO_ESSENCIA_MAX, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
    Integer custoEssencia,
    List<String> tags,
    @Size(max = 40) List<@NotBlank @Size(max = 100) String> badalares,
    List<Long> classeIds,
    @Min(0) @Max(100) Integer nivelMinimo,
    Long evoluiDeId
) {}
