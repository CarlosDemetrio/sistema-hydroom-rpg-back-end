package br.com.hydroom.rpg.fichacontrolador.dto.response;

/** Vantagem cuja descrição pede renascimento. {@code personagensQueTem} não conta mortos nem abandonados. */
public record VantagemComRenascimentoResponse(Long id, String nome, int exige, long personagensQueTem) {}
