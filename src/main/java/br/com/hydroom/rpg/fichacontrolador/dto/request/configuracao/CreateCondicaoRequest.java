package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreateCondicaoRequest(
        @NotNull(message = ValidationMessages.Condicao.JOGO_OBRIGATORIO)
        Long jogoId,

        @NotBlank(message = ValidationMessages.Condicao.NOME_OBRIGATORIO)
        @Size(max = 50, message = ValidationMessages.Condicao.NOME_TAMANHO)
        String nome,

        @Size(max = 500, message = ValidationMessages.Condicao.DESCRICAO_TAMANHO)
        String descricao,

        @NotNull(message = ValidationMessages.Condicao.COR_OBRIGATORIA)
        @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = ValidationMessages.Condicao.COR_FORMATO)
        String cor,

        @NotNull(message = ValidationMessages.Condicao.DURACAO_OBRIGATORIA)
        DuracaoCondicao duracaoTipo,

        @Min(value = 1, message = ValidationMessages.Condicao.RODADAS_FAIXA)
        @Max(value = 99, message = ValidationMessages.Condicao.RODADAS_FAIXA)
        Integer duracaoRodadas,

        Boolean acumula,

        Boolean jogadorPodeAplicar,

        @Min(value = 0, message = ValidationMessages.Condicao.DANO_FAIXA)
        @Max(value = 999, message = ValidationMessages.Condicao.DANO_FAIXA)
        Integer danoPorRodada,

        Integer ordemExibicao,

        List<@NotNull @Valid EfeitoCondicaoRequest> efeitos
) {}
