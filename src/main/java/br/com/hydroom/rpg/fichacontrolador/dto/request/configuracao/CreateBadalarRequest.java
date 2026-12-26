package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar;
import jakarta.validation.constraints.*;

public record CreateBadalarRequest(
        @NotNull Long jogoId,
        @NotBlank @Size(max = 100) String nome,
        @Size(max = 1000) String descricao,
        @NotNull TipoBadalar tipo,
        @Min(0) @Max(999) Integer custoAtivacao,
        @Min(0) @Max(999) Integer custoTurno,
        @Size(max = 200) String bonusUsados,
        @Size(max = 500) String bonusConcedido,
        @Size(max = 500) String efeitoEscala,
        @Size(max = 300) String contramedida,
        @Size(max = 1000) String treino,
        @Min(0) Integer ordemExibicao
) {}
