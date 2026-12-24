package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.Pattern;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.Size;

/**
 * Request DTO para atualizar uma raça existente.
 *
 * @param nome Nome da raça
 * @param descricao Descrição da raça
 * @param ordemExibicao Ordem de exibição
 */
public record UpdateRacaRequest(
    @Size(min = ValidationMessages.Limites.RACA_NOME_MIN,
          max = ValidationMessages.Limites.RACA_NOME_MAX,
          message = ValidationMessages.Raca.NOME_TAMANHO)
    @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,

    @Size(max = ValidationMessages.Limites.RACA_DESCRICAO_MAX,
          message = ValidationMessages.Raca.DESCRICAO_TAMANHO)
    String descricao,

    Integer ordemExibicao
) {}
