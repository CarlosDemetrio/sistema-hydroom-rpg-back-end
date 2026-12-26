package br.com.hydroom.rpg.fichacontrolador.model.enums;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Onde a parte fica no desenho do corpo; {@code FORA} fica fora dele. */
public enum PosicaoNoCorpo {
    CABECA, TRONCO, BRACO_DIREITO, BRACO_ESQUERDO, MAO_DIREITA, MAO_ESQUERDA,
    PERNA_DIREITA, PERNA_ESQUERDA, PE_DIREITO, PE_ESQUERDO, FORA;

    /** Só por palavras inteiras, sem acento: "peito" não é "pé". */
    public static PosicaoNoCorpo peloNome(String nome) {
        if (nome == null) {
            return FORA;
        }
        List<String> palavras = Arrays.asList(Normalizer.normalize(nome, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .split("[^a-z]+"));
        if (tem(palavras, "cabeca", "cranio", "rosto")) {
            return CABECA;
        }
        if (tem(palavras, "tronco", "torso", "peito", "torax", "abdomen")) {
            return TRONCO;
        }
        boolean direito = palavras.stream().anyMatch(p -> p.startsWith("direit"));
        if (!direito && palavras.stream().noneMatch(p -> p.startsWith("esquerd"))) {
            return FORA;
        }
        if (palavras.contains("braco")) {
            return direito ? BRACO_DIREITO : BRACO_ESQUERDO;
        }
        if (palavras.contains("mao")) {
            return direito ? MAO_DIREITA : MAO_ESQUERDA;
        }
        if (palavras.contains("perna")) {
            return direito ? PERNA_DIREITA : PERNA_ESQUERDA;
        }
        if (palavras.contains("pe")) {
            return direito ? PE_DIREITO : PE_ESQUERDO;
        }
        return FORA;
    }

    private static boolean tem(List<String> palavras, String... procuradas) {
        return Arrays.stream(procuradas).anyMatch(palavras::contains);
    }
}
