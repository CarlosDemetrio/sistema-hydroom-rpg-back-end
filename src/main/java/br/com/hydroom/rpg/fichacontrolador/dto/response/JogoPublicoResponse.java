package br.com.hydroom.rpg.fichacontrolador.dto.response;

/** Jogo que o usuário atual ainda pode solicitar para entrar. */
public record JogoPublicoResponse(
        Long id,
        String nome,
        String descricao,
        String nomeMestre,
        Integer totalJogadores,
        boolean entradaComAprovacao
) {}
