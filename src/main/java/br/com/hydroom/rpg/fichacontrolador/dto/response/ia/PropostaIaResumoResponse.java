package br.com.hydroom.rpg.fichacontrolador.dto.response.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;

import java.time.LocalDateTime;

/** Linha do histórico. {@code podeDesfazer} só na última aplicada do jogo. */
public record PropostaIaResumoResponse(
        Long id,
        String origemNome,
        StatusPropostaIa status,
        String resumo,
        Integer fichasAfetadas,
        Long desfazDe,
        boolean podeDesfazer,
        String pedidaPor,
        String aplicadaPor,
        LocalDateTime dataCriacao,
        LocalDateTime aplicadaEm,
        LocalDateTime expiraEm
) {
}
