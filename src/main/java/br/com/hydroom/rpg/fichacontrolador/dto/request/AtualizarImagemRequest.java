package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import jakarta.validation.constraints.Size;

/**
 * Request para atualização parcial de metadados de imagem (título, ordem e, em NPC, só para o Mestre).
 * O arquivo é imutável após o upload; o tipo só muda para promover a imagem a retrato (AVATAR).
 * Campos nulos são ignorados (NullValuePropertyMappingStrategy.IGNORE no mapper).
 */
public record AtualizarImagemRequest(
    @Size(max = 200, message = "Título deve ter no máximo 200 caracteres")
    String titulo,

    Integer ordemExibicao,

    Boolean soDoMestre,

    TipoImagem tipoImagem
) {
    public AtualizarImagemRequest(String titulo, Integer ordemExibicao) {
        this(titulo, ordemExibicao, null, null);
    }

    public AtualizarImagemRequest(String titulo, Integer ordemExibicao, Boolean soDoMestre) {
        this(titulo, ordemExibicao, soDoMestre, null);
    }
}
