package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;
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
    Long avatarImagemId,
    /** O título que aparece junto do nome; nulo sem título exibido. */
    String titulo,
    /** Só para o Mestre do jogo e o ADMIN, em NPC. Nulo para Jogador e em ficha de jogador. */
    List<String> tags,
    /** Os três só em companheiro; em NPC, só para o Mestre do jogo. */
    Long donoFichaId,
    String donoNome,
    String tipoCompanheiro,
    /** Só em NPC e companheiro; nulo em ficha de jogador. */
    Boolean semLimiteDePontos,
    /** True se o personagem é de conta banida; só para o Mestre do jogo. Nulo no resto. */
    Boolean contaBanida
) {
    /** O que o Jogador vê de um NPC: o nome e a imagem. */
    public FichaResponse soNomeEImagem() {
        return new FichaResponse(id, jogoId, nome, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, isNpc, null, null, null, false, null, null, avatarImagemId, null, null,
                null, null, null, null, null);
    }

    public FichaResponse comAcessoAosNumeros() {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, true,
                dataCriacao, dataUltimaAtualizacao, avatarImagemId, titulo, null, null, null, null, semLimiteDePontos, contaBanida);
    }

    public FichaResponse comAvatar(Long imagemId) {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, jogadorTemAcessoStats,
                dataCriacao, dataUltimaAtualizacao, imagemId, titulo, tags, donoFichaId, donoNome,
                tipoCompanheiro, semLimiteDePontos, contaBanida);
    }

    public FichaResponse comTitulo(String tituloExibido) {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, jogadorTemAcessoStats,
                dataCriacao, dataUltimaAtualizacao, avatarImagemId, tituloExibido, tags, donoFichaId, donoNome,
                tipoCompanheiro, semLimiteDePontos, contaBanida);
    }

    public FichaResponse comTags(List<String> tagsDoNpc) {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, jogadorTemAcessoStats,
                dataCriacao, dataUltimaAtualizacao, avatarImagemId, titulo, tagsDoNpc, donoFichaId, donoNome,
                tipoCompanheiro, semLimiteDePontos, contaBanida);
    }

    public FichaResponse comDono(Long donoId, String nomeDoDono, String tipo) {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, jogadorTemAcessoStats,
                dataCriacao, dataUltimaAtualizacao, avatarImagemId, titulo, tags, donoId, nomeDoDono, tipo,
                semLimiteDePontos, contaBanida);
    }

    public FichaResponse comContaBanida() {
        return new FichaResponse(id, jogoId, nome, jogadorId, racaId, racaNome, classeId, classeNome,
                generoId, generoNome, indoleId, indoleNome, presencaId, presencaNome, nivel, xp,
                renascimentos, isNpc, descricao, status, visivelGlobalmente, jogadorTemAcessoStats,
                dataCriacao, dataUltimaAtualizacao, avatarImagemId, titulo, tags, donoFichaId, donoNome,
                tipoCompanheiro, semLimiteDePontos, true);
    }
}
