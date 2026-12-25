package br.com.hydroom.rpg.fichacontrolador.model.enums;

/**
 * Tipo de vantagem no sistema Klayrah RPG.
 *
 * <ul>
 *   <li>VANTAGEM -- comprada pelo jogador com custo de pontos de vantagem</li>
 *   <li>INSOLITUS -- concedida pelo Mestre sem custo de pontos (poderes especiais, bencaos divinas, etc.)</li>
 *   <li>DESVANTAGEM -- sem custo e com efeitos negativos; pode devolver pontos de vantagem</li>
 *   <li>TITULO -- dado só pelo Mestre, sem custo, um nível, com efeito ou não</li>
 * </ul>
 */
public enum TipoVantagem {
    VANTAGEM,
    INSOLITUS,
    DESVANTAGEM,
    TITULO
}
