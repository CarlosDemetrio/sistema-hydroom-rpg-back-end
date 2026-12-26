package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Itens prontos que o catálogo mudou e o jogo pode atualizar. {@code novos}: itens que o jogo ainda não tem. */
public record AtualizacaoDeItensResponse(List<Item> itens, int novos) {

    public enum Situacao { ATUALIZA, ALTERADO }

    public record Item(Long id, String nome, String tipo, String raridade, String icone, Situacao situacao,
                       List<String> entra, List<String> sai, String descricao, List<String> avisos) {}
}
