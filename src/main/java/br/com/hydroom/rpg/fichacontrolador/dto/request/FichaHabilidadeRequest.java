package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Uma da lista ({@code habilidadeConfigId}) ou a própria (os outros quatro), nunca os dois. */
public record FichaHabilidadeRequest(
        Long habilidadeConfigId,
        @Size(max = 100) String nome,
        @Size(max = 500) String danoEfeito,
        @Size(max = 1000) String descricao,
        @Min(value = 0, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
        @Max(value = ValidationMessages.Limites.CUSTO_ESSENCIA_MAX, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
        Integer custoEssencia
) {}
