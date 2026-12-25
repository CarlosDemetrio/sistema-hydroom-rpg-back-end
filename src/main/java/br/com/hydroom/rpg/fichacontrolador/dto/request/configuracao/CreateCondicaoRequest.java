package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreateCondicaoRequest(
        @NotNull(message = "Informe o jogo")
        Long jogoId,

        @NotBlank(message = "Dê um nome à condição")
        @Size(max = 50, message = "O nome tem no máximo 50 caracteres")
        String nome,

        @Size(max = 500, message = "A descrição tem no máximo 500 caracteres")
        String descricao,

        @NotNull(message = "Informe a cor")
        @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "A cor deve estar no formato #RRGGBB")
        String cor,

        @NotNull(message = "Informe quanto a condição dura")
        DuracaoCondicao duracaoTipo,

        @Min(value = 1, message = "As rodadas vão de 1 a 99")
        @Max(value = 99, message = "As rodadas vão de 1 a 99")
        Integer duracaoRodadas,

        Boolean acumula,

        Boolean jogadorPodeAplicar,

        @Min(value = 0, message = "O dano por rodada vai de 0 a 999")
        @Max(value = 999, message = "O dano por rodada vai de 0 a 999")
        Integer danoPorRodada,

        Integer ordemExibicao,

        List<@NotNull @Valid EfeitoCondicaoRequest> efeitos
) {}
