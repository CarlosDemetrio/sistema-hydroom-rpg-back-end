package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import java.util.List;

/** A escada de renascimento e ascensão de quem não gravou a sua. */
public final class EscadaPadrao {

    /** Faces do dado de cada etapa, na ordem. */
    public static final List<Integer> FACES = List.of(4, 6, 8, 10, 12);

    public static final int GLORIA_POR_CICLO = 10;
    public static final int GLORIA_PARA_ASCENDER = 10;

    public static final int RENASCER_DADO_BASE = 6;
    public static final int RENASCER_PONTOS_VANTAGEM = 20;
    public static final int RENASCER_PONTOS_OUTROS = 20;

    /** Por cento a mais de XP por renascimento. Só em jogo novo: vazio num jogo que já existia é 0. */
    public static final int RENASCER_XP_A_MAIS_JOGO_NOVO = 10;

    public static final int VIDA_INICIAL = 15;

    public static final int AMEACA_POR_RENASCIMENTO = 5;
    public static final int AMEACA_POR_ASCENSAO = 2;

    public static final int NPC_ATRIBUTOS_POR_RENASCIMENTO = 25;
    public static final int NPC_BONUS_POR_RENASCIMENTO = 20;

    private EscadaPadrao() {
    }
}
