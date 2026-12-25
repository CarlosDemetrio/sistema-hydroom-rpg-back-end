package br.com.hydroom.rpg.fichacontrolador.model.enums;

/** Como a fórmula de custo da vantagem é cobrada. */
public enum ModoCustoVantagem {

    /** A fórmula dá o custo total no nível atingido: subir cobra a diferença, nunca menos que zero. */
    TOTAL,

    /** A fórmula dá o preço daquele nível: os anteriores somam. */
    POR_NIVEL
}
