package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;

/**
 * Regras de Influência do jogo. Sem gravar, vale a tabela de fábrica.
 * {@code jogadorVe}: o jogador vê o próprio nível; nulo é não.
 */
public record ConfigInfluencia(List<Acao> acoes, Integer maximoGanho, Integer maximoPerda,
                               Integer pontosPorNivel, Integer nivelInicial, Boolean jogadorVe) {

    /** Pontos positivos são ganho; negativos, perda. */
    public record Acao(String nome, int pontos) {}

    public static final ConfigInfluencia PADRAO = new ConfigInfluencia(List.of(
            new Acao("Interpretação coerente e constante", 1),
            new Acao("Participação ativa", 1),
            new Acao("Respeito ao turno e à cena", 1),
            new Acao("Pontualidade (até 15 minutos)", 1),
            new Acao("Engajamento fora da sessão", 1),
            new Acao("Participar dos encontros do grupo", 1),
            new Acao("Atraso sem aviso", -1),
            new Acao("Falta sem justificativa", -1),
            new Acao("Climinha, indireta ou birra", -2),
            new Acao("Interromper cena alheia", -1),
            new Acao("Desengajamento total", -1),
            new Acao("Ignorar marcação no grupo", -1),
            new Acao("Mentir para o grupo", -1)), 4, 3, 3, 5, false);
}
