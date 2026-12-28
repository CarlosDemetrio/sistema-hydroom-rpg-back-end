package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;

import java.time.LocalDateTime;

/**
 * DTO de resposta para uma imagem de ficha.
 */
public record FichaImagemResponse(
    Long id,
    Long fichaId,
    String url,
    String urlMiniatura,
    String titulo,
    TipoImagem tipoImagem,
    Integer ordemExibicao,
    LocalDateTime dataCriacao,
    LocalDateTime dataUltimaAtualizacao,
    /** Só para o Mestre; nulo é visível ao jogador. */
    Boolean soDoMestre
) {
    /** O que o Jogador recebe de uma imagem de NPC: o arquivo, sem texto. */
    public FichaImagemResponse semTexto() {
        return new FichaImagemResponse(id, fichaId, url, urlMiniatura, null, tipoImagem, ordemExibicao,
                null, null, null);
    }
}
