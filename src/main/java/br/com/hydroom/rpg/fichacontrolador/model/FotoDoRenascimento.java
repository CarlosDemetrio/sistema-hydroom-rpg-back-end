package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;

/**
 * O que o ato mudou, para poder ser desfeito. {@code atuais} é nulo no informado e em ato antigo;
 * {@code digitados} só existe no informado.
 */
public record FotoDoRenascimento(List<Atributo> atributos, List<Outros> outros, Atuais atuais,
                                 Digitados digitados) {

    public FotoDoRenascimento(List<Atributo> atributos, List<Outros> outros) {
        this(atributos, outros, null, null);
    }

    /** Vida e essência atuais de antes e de logo depois do ato: iguais às de depois, nada mexeu nelas. */
    public record Atuais(Atual antes, Atual depois) {
    }

    /** O que o Mestre digitou ao informar. Pontos nulos: o calculado. */
    public record Digitados(Integer aptidao, Integer vantagem, Integer renascimentos, Integer ascensoes) {
    }

    public record Atual(int vida, int essencia) {
    }

    /** Base e nível de antes. */
    public record Atributo(Long atributoConfigId, int base, int nivel) {
    }

    /** O que se ganhou em Outros: num atributo ou num bônus. */
    public record Outros(Long atributoConfigId, Long bonusConfigId, int valor) {
    }
}
