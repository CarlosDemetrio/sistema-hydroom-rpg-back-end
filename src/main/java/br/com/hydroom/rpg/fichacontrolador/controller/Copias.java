package br.com.hydroom.rpg.fichacontrolador.controller;

import java.util.Arrays;

/** X-Copias: os selos das cópias que a borda (Worker) já tem, separados por vírgula. */
public final class Copias {

    private Copias() {
    }

    public static boolean tem(String copias, String selo) {
        return copias != null && Arrays.stream(copias.split(",")).anyMatch(c -> c.strip().equals(selo));
    }
}
