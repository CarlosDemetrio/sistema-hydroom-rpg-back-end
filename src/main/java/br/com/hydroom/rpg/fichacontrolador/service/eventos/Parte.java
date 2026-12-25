package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import java.util.Locale;

/** Pedaço da ficha que mudou. */
public enum Parte {
    FICHA, ESTADO, VANTAGENS, ITENS, PROSPECCAO, ANOTACOES, IMAGENS;

    String codigo() {
        return name().toLowerCase(Locale.ROOT);
    }
}
