package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.constraints.Pattern;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Request DTO para atualizar uma vantagem existente.
 *
 * @param nome Nome da vantagem
 * @param descricao Descrição da vantagem
 * @param nivelMaximo Nível máximo da vantagem
 * @param formulaCusto Fórmula para cálculo do custo
 * @param descricaoEfeito Descrição do efeito da vantagem
 * @param ordemExibicao Ordem de exibição
 */
public record UpdateVantagemRequest(
    @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
    @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,

    @Pattern(regexp = "^$|^.{2,5}$", message = "Sigla deve ter entre 2 e 5 caracteres")
    String sigla,

    @Size(max = 1000, message = "Descrição deve ter no máximo 1000 caracteres")
    String descricao,

    @Min(value = 1, message = "Nível máximo deve ser no mínimo 1")
    Integer nivelMaximo,

    @Size(max = 100, message = "Fórmula de custo deve ter no máximo 100 caracteres")
    String formulaCusto,

    @Size(max = 500, message = "Descrição do efeito deve ter no máximo 500 caracteres")
    String descricaoEfeito,

    Integer ordemExibicao,

    Long categoriaVantagemId,

    TipoVantagem tipoVantagem,

    Boolean permiteEscolhaJogador,

    @Min(value = 0, message = "Pontos devolvidos não podem ser negativos")
    @Max(value = 100, message = "Pontos devolvidos: no máximo 100")
    Integer pontosDevolvidos,

    /** Só chega por item ou pelo Mestre. */
    Boolean soDeItem
) {}
