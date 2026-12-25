package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.time.LocalDateTime;

/**
 * DTO de resposta para a Ficha de personagem.
 */
public record FichaResponse(
    Long id,
    Long jogoId,
    String nome,
    Long jogadorId,
    Long racaId,
    String racaNome,
    Long classeId,
    String classeNome,
    Long generoId,
    String generoNome,
    Long indoleId,
    String indoleNome,
    Long presencaId,
    String presencaNome,
    Integer nivel,
    Long xp,
    Integer renascimentos,
    boolean isNpc,
    String descricao,
    String status,
    /** Null para fichas de jogadores; true/false para NPCs. */
    Boolean visivelGlobalmente,
    /**
     * Null para fichas de jogadores. Para NPCs: true se o Jogador atual tem acesso
     * aos stats via FichaVisibilidade, false caso contrário. Preenchido no service.
     */
    Boolean jogadorTemAcessoStats,
    LocalDateTime dataCriacao,
    LocalDateTime dataUltimaAtualizacao,
    /** Id da imagem de avatar; nulo quando a ficha não tem. */
    Long avatarImagemId
) {
    /** O que o Jogador vê de um NPC sem os números liberados: só o nome e a imagem. */
    public FichaResponse soNomeEImagem() {
        return new FichaResponse(id, jogoId, nome, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, isNpc, null, null, null, false, null, null, avatarImagemId);
    }

    public FichaResponse comAcessoAosNumeros() {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, true,
                dataCriacao, dataUltimaAtualizacao, avatarImagemId);
    }

    public FichaResponse comAvatar(Long imagemId) {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, jogadorTemAcessoStats,
                dataCriacao, dataUltimaAtualizacao, imagemId);
    }
}
