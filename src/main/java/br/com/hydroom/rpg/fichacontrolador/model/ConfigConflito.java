package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;

/**
 * Regras da luta. Os textos são siglas; {@code ataqueMagico} e as reduções nulos são "não usar".
 * {@code dadoMagia} são as faces do dado da magia de grande porte, e zero a desliga.
 */
public record ConfigConflito(String iniciativa, String ataqueFisico, String ataqueMagico, List<String> defesas,
                             String reducaoFisica, String reducaoMagica,
                             boolean superSucesso, boolean erroFatal, int rodadas,
                             int preparoMagia, int dadoMagia) {

    public static final ConfigConflito PADRAO =
            new ConfigConflito("INI", "BBA", "BBM", List.of("BLO", "REF"), "VIG", "SAB", true, true, 100, 1, 10);
}
