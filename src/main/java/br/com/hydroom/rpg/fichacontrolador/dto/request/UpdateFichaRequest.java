package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para atualização de uma Ficha de personagem.
 * Todos os campos são opcionais (null = não alterar).
 */
public record UpdateFichaRequest(

    @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
    String nome,

    Long racaId,

    Long classeId,

    Long generoId,

    Long indoleId,

    Long presencaId,

    Long xp,

    Integer renascimentos,

    @Size(max = 2000, message = "Descrição deve ter no máximo 2000 caracteres")
    String descricao,

    /** Só vale em companheiro; em outra ficha é ignorado. */
    @Size(max = 40, message = "Tipo deve ter no máximo 40 caracteres")
    String tipoCompanheiro,

    /** Só o Mestre, em NPC e companheiro; em outra ficha é ignorado. */
    Boolean semLimiteDePontos
) {
    public UpdateFichaRequest(String nome, Long racaId, Long classeId, Long generoId, Long indoleId,
                              Long presencaId, Long xp, Integer renascimentos, String descricao,
                              String tipoCompanheiro) {
        this(nome, racaId, classeId, generoId, indoleId, presencaId, xp, renascimentos, descricao,
                tipoCompanheiro, null);
    }

    public UpdateFichaRequest(String nome, Long racaId, Long classeId, Long generoId, Long indoleId,
                              Long presencaId, Long xp, Integer renascimentos, String descricao) {
        this(nome, racaId, classeId, generoId, indoleId, presencaId, xp, renascimentos, descricao, null, null);
    }
}
