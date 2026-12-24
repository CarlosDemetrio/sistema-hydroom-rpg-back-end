package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/**
 * Situação de uma vantagem do jogo para uma ficha: se dá para comprar, por quanto e, se não, por quê.
 *
 * @param nivelAtual        0 quando a ficha ainda não tem a vantagem
 * @param custoProximoNivel pontos que faltam pagar para o próximo nível; nulo no máximo ou com fórmula inválida
 * @param motivos           um motivo por grupo de pré-requisito não atendido, mais saldo ou nível máximo
 * @param exclusivaDe       raças e classes a que a vantagem é restrita (listas vazias se não for)
 * @param foraDoPerfil      a raça ou a classe da ficha não atende à restrição
 * @param irregular         a ficha tem a vantagem, comprada, mas saiu do perfil dela
 */
public record VantagemDisponivelResponse(
    Long vantagemConfigId,
    Integer nivelAtual,
    Integer nivelMaximo,
    Integer custoProximoNivel,
    boolean podeComprar,
    List<String> motivos,
    ExclusivaDe exclusivaDe,
    boolean foraDoPerfil,
    boolean irregular
) {
    public record ExclusivaDe(List<String> racas, List<String> classes) {}
}
