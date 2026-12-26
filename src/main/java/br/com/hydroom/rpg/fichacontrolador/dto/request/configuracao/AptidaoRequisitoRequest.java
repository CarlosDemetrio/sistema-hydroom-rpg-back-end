package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Uma condição para gastar pontos na aptidão; o alvo depende do tipo. */
public record AptidaoRequisitoRequest(
    @NotNull(message = "Informe o grupo da condição") @Min(value = 0, message = "Grupo inválido") Integer grupo,
    @NotNull(message = "Escolha o que exigir") TipoPreRequisito tipo,
    Long requisitoId,
    @Min(1) Integer nivelMinimo,
    Long racaId,
    Long classeId,
    Long atributoId,
    Long aptidaoId,
    @Min(1) Integer valorMinimo
) {}
