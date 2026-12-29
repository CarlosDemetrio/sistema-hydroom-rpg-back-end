package br.com.hydroom.rpg.fichacontrolador.dto.defaults;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;

/**
 * DTO default para pré-requisitos de vantagem.
 * A referência é feita por sigla para evitar ambiguidades e facilitar a resolução durante a inicialização.
 * {@code requisitoSigla} e {@code nivelMinimo} valem para VANTAGEM; {@code valorMinimo}, para os outros tipos.
 * {@code alvoSigla} é o atributo ou o bônus exigido, em ATRIBUTO e BONUS.
 */
public record VantagemPreRequisitoDefault(
        String requisitoSigla,
        Integer nivelMinimo,
        TipoPreRequisito tipo,
        Integer valorMinimo,
        String alvoSigla
) {
    public VantagemPreRequisitoDefault(String requisitoSigla, Integer nivelMinimo) {
        this(requisitoSigla, nivelMinimo, TipoPreRequisito.VANTAGEM, null, null);
    }
}
