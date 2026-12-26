package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Peso, preço e quem pode abrir são calculados das peças, nunca gravados. */
public record KitConfigResponse(
    Long id,
    Long jogoId,
    String nome,
    String descricao,
    String icone,
    int ordemExibicao,
    BigDecimal pesoTotal,
    /** Nulo se faltar o preço de alguma peça. */
    Integer valorTotal,
    boolean jogadorPodeAbrir,
    List<Peca> pecas,
    LocalDateTime dataCriacao,
    LocalDateTime dataUltimaAtualizacao
) {
    public record Peca(Long itemConfigId, String nome, String icone, ImagemCadastroResponse imagem,
                       int quantidade, BigDecimal peso, Integer valor) {}
}
