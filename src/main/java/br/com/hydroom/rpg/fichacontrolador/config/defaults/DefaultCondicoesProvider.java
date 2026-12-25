package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;

import java.util.List;

/** Condições com que um jogo nasce. Os números são um chute inicial para o Mestre ajustar. */
public final class DefaultCondicoesProvider {

    /** O alvo é o nome do atributo, do bônus ou da aptidão no jogo. */
    public record Efeito(String alvo, int valor) {}

    public record Condicao(String nome, String descricao, String cor, DuracaoCondicao duracao, Integer rodadas,
                           boolean acumula, Integer danoPorRodada, boolean jogadorPodeAplicar,
                           List<Efeito> efeitos) {}

    private DefaultCondicoesProvider() {
    }

    public static List<Condicao> condicoes() {
        return List.of(
                new Condicao("Envenenado", "O veneno corrói o vigor a cada rodada.", "#2E7D32",
                        DuracaoCondicao.RODADAS, 3, true, 1, false, List.of(new Efeito("Vigor", -5))),
                new Condicao("Caído", "No chão, até se levantar.", "#8D6E63",
                        DuracaoCondicao.ATE_RETIRAR, null, false, null, true,
                        List.of(new Efeito("Esquiva", -2), new Efeito("Reflexo", -2))),
                new Condicao("Atordoado", "Sem reagir direito por uma rodada.", "#F9A825",
                        DuracaoCondicao.RODADAS, 1, false, null, false,
                        List.of(new Efeito("Iniciativa", -3), new Efeito("Reflexo", -3))),
                new Condicao("Cego", "Não enxerga.", "#455A64",
                        DuracaoCondicao.ATE_RETIRAR, null, false, null, false,
                        List.of(new Efeito("Percepção", -5), new Efeito("B.B.A", -3), new Efeito("Esquiva", -3))),
                new Condicao("Amedrontado", "O medo atrapalha o ataque e a concentração.", "#6A1B9A",
                        DuracaoCondicao.RODADAS, 3, false, null, false,
                        List.of(new Efeito("B.B.A", -2), new Efeito("B.B.M", -2))),
                new Condicao("Sangrando", "Perde vida a cada rodada até estancar.", "#C62828",
                        DuracaoCondicao.ATE_RETIRAR, null, true, 2, true, List.of()),
                new Condicao("Abençoado", "Uma bênção guia os golpes.", "#1565C0",
                        DuracaoCondicao.ATE_DESCANSAR, null, false, null, false,
                        List.of(new Efeito("B.B.A", 2), new Efeito("B.B.M", 2))),
                new Condicao("Inspirado", "Mente desperta.", "#00838F",
                        DuracaoCondicao.ATE_DESCANSAR, null, false, null, false,
                        List.of(new Efeito("Percepção", 2), new Efeito("Raciocínio", 2))));
    }
}
