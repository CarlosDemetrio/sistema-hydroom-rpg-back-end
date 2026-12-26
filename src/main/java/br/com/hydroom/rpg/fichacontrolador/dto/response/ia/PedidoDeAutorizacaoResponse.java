package br.com.hydroom.rpg.fichacontrolador.dto.response.ia;

import java.util.List;

/**
 * O que a tela mostra antes de o Mestre autorizar.
 *
 * @param nome    como o cliente se apresentou: não é conferido por ninguém
 * @param retorno para onde a autorização vai: é o que diz quem está pedindo
 * @param local   se o retorno é um programa no próprio computador da pessoa
 */
public record PedidoDeAutorizacaoResponse(String nome, String retorno, boolean local, List<String> escopos,
                                          List<JogoParaConectar> jogos) {

    public record JogoParaConectar(Long id, String nome) {
    }
}
