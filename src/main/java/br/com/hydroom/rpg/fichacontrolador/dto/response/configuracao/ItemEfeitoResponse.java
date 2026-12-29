package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;

/**
 * Response para um efeito de item.
 */
public record ItemEfeitoResponse(
    Long id,
    TipoItemEfeito tipoEfeito,
    Long atributoAlvoId,
    Long aptidaoAlvoId,
    Long bonusAlvoId,
    Integer valorFixo,
    String formula,
    String descricaoEfeito,
    AlvoEfeito alvoFormula,
    String dadoNome,
    Integer dadoFaces,
    Integer dadoQuantidade,
    /** Preenchido em registro antigo incompleto, que não entra na conta. */
    String problema,
    Long vantagemAlvoId,
    String vantagemAlvoNome,
    Integer vantagemNivel,
    Long condicaoAlvoId,
    String condicaoAlvoNome,
    Long habilidadeAlvoId,
    String habilidadeAlvoNome,
    String habilidadeNome,
    String habilidadeDano,
    String habilidadeDescricao,
    Integer habilidadeCusto
) {}
