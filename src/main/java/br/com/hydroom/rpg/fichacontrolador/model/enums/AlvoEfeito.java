package br.com.hydroom.rpg.fichacontrolador.model.enums;

/** Número da ficha que um efeito temporário muda. */
public enum AlvoEfeito {
    ATRIBUTO, APTIDAO, BONUS, VIDA, ESSENCIA, AMEACA;

    /** Só estes apontam para uma configuração do jogo. */
    public boolean temConfig() {
        return this == ATRIBUTO || this == APTIDAO || this == BONUS;
    }
}
