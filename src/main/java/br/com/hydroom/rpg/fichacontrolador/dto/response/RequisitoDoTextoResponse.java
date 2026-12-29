package br.com.hydroom.rpg.fichacontrolador.dto.response;

/**
 * Vantagem cujo requisito está só na descrição. {@code antes} é o texto de hoje e {@code depois} o que passa
 * a ser exigido. Os personagens não contam mortos nem abandonados.
 */
public record RequisitoDoTextoResponse(Long id, String nome, String antes, String depois,
                                       long personagensQueTem, long personagensQueNaoCumprem) {}
