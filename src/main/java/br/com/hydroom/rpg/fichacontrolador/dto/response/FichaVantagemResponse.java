package br.com.hydroom.rpg.fichacontrolador.dto.response;

/**
 * Response com dados de uma vantagem de uma ficha (comprada ou concedida pelo Mestre).
 */
public record FichaVantagemResponse(
    Long id,
    Long vantagemConfigId,
    String nomeVantagem,
    String categoriaNome,
    String tipoVantagem,
    Integer nivelAtual,
    Integer nivelMaximo,
    Integer custoPago,
    Boolean concedidoPeloMestre,
    String origem,
    Integer custoProximoNivel,
    /** Vazia quando a vantagem não dá dado. */
    java.util.List<DadoVantagemResponse> dados,
    Integer pontosDevolvidos,
    /** RACA, CLASSE, MESTRE ou COMPRADA. Nulo: veio do sistema e a raça e a classe atuais não a dão mais. */
    String concedidaPor,
    /** Itens equipados que dão ou elevam a vantagem; vazia no resto. */
    java.util.List<String> pelosItens,
    /** O nível sem os itens. Nulo: a vantagem só vem de um item. {@code nivelAtual} é o que vale. */
    Integer nivelComprado
) {}
