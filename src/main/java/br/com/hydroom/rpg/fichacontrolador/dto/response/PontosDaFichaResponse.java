package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/**
 * Placar de pontos da ficha. {@code aptidao} nula: parte desligada no jogo.
 *
 * @param bonusAMais pontos em bônus e atributos além do que um jogador teria, em NPC e companheiro
 */
public record PontosDaFichaResponse(Saldo atributo, Saldo aptidao, Saldo vantagem, List<BonusAMais> bonusAMais) {

    public enum Origem { DIFICULDADE, RENASCIMENTOS }

    /** {@code saldo} negativo: passou. {@code doJogador} e {@code aMais}: só o Mestre, em NPC e companheiro. */
    public record Saldo(int total, int gastos, int saldo, Integer doJogador, Integer aMais) {
        public static Saldo de(int total, int gastos, Integer doJogador) {
            return new Saldo(total, gastos, total - gastos, doJogador, doJogador == null ? null : gastos - doJogador);
        }
    }

    /** Um dos dois ids vem preenchido. */
    public record BonusAMais(Long bonusConfigId, Long atributoConfigId, String nome, int valor, Origem origem) {
    }
}
