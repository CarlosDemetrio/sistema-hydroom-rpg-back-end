package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.Pattern;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request DTO para atualizar uma classe existente.
 * Campos null não serão atualizados.
 *
 * @param nome Nome da classe
 * @param descricao Descrição da classe
 * @param ordemExibicao Ordem de exibição na interface
 */
public record UpdateClasseRequest(
    @Size(min = ValidationMessages.Limites.CLASSE_NOME_MIN,
          max = ValidationMessages.Limites.CLASSE_NOME_MAX,
          message = ValidationMessages.ClassePersonagem.NOME_TAMANHO)
    @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,

    @Size(max = ValidationMessages.Limites.CLASSE_DESCRICAO_MAX,
          message = ValidationMessages.ClassePersonagem.DESCRICAO_TAMANHO)
    String descricao,

    Integer ordemExibicao,

    List<Long> racaIds,

    Boolean insolita
) {}
