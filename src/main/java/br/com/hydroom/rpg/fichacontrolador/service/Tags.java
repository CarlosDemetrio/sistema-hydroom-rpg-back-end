package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Limpeza e limites das tags livres de itens, habilidades e NPCs. */
public final class Tags {

    private static final int MAXIMO = 20;
    private static final int CARACTERES = 40;
    /** Espaço, quebra de linha ou caractere de controle (o PostgreSQL recusa o nulo). */
    private static final Pattern ESPACOS = Pattern.compile("[\\s\\p{Cc}]+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern LARGURA_ZERO = Pattern.compile("[\\x{200B}\\x{2060}\\x{FEFF}]");
    /** Os juntores U+200C e U+200D só saem das pontas: no meio, formam emoji composto. */
    private static final Pattern PONTAS = Pattern.compile("^[ \\x{200C}\\x{200D}]+|[ \\x{200C}\\x{200D}]+$");

    private Tags() {
    }

    /** Nulo devolve lista vazia. Repetida sem olhar caixa nem acento: fica a primeira escrita. */
    public static List<String> limpar(List<String> tags) {
        Map<String, String> limpas = new LinkedHashMap<>();
        if (tags != null) {
            for (String tag : tags) {
                if (tag == null) {
                    continue;
                }
                String visivel = LARGURA_ZERO.matcher(tag).replaceAll("");
                String limpa = PONTAS.matcher(ESPACOS.matcher(visivel).replaceAll(" ")).replaceAll("");
                if (limpa.isEmpty()) {
                    continue;
                }
                if (limpa.length() > CARACTERES) {
                    throw recusa("Cada tag pode ter no máximo " + CARACTERES + " caracteres.");
                }
                limpas.putIfAbsent(AvaliadorAparencia.comparavel(limpa), limpa);
            }
        }
        if (limpas.size() > MAXIMO) {
            throw recusa("Use no máximo " + MAXIMO + " tags.");
        }
        return new ArrayList<>(limpas.values());
    }

    private static CampoForaDaRegraException recusa(String mensagem) {
        return new CampoForaDaRegraException("Tags inválidas", Map.of("tags", mensagem));
    }
}
