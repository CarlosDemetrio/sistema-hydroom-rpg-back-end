package br.com.hydroom.rpg.fichacontrolador.service.conflito;

import java.util.*;
import java.util.function.IntUnaryOperator;

/** A luta inteira, sem banco nem Spring. {@code dado} recebe as faces e devolve de 1 até elas. */
final class MotorDeConflito {

    static final int A = 0, B = 1, EMPATE = -1;

    record Dado(int quantidade, int faces) {}

    record Lutador(String nome, int vida, int iniciativa, int ataque, boolean magico, int defesa,
                   int reducaoFisica, int reducaoMagica, List<Dado> arma, int nivel, int magias) {}

    /**
     * {@code preparoMagia} em rodadas; {@code dadoMagia} são as faces do dado, e zero desliga a magia de grande porte.
     * {@code limiteDiferenca} limita a diferença entre os bônus de ataque e defesa; zero não limita.
     */
    record Regras(boolean superSucesso, boolean erroFatal, int rodadas, int preparoMagia, int dadoMagia,
                  int limiteDiferenca) {}

    enum Desfecho { ACERTOU, DEFENDEU, SUPER_ACERTO, SUPER_DEFESA, ERRO_FATAL, DESCUIDO_FATAL, DOIS_ERROS,
        COMECA_MAGIA, PREPARA_MAGIA, PERDE_MAGIA, SOLTA_MAGIA }

    /**
     * Lados e posições de quem bate e de quem defende; dano em cada um e a vida com que ficaram.
     * Em COMECA_MAGIA, PREPARA_MAGIA e PERDE_MAGIA o alvo é -1. Em PERDE_MAGIA, {@code ataque} é a soma do teste
     * e {@code defesa} o número que precisava alcançar. SOLTA_MAGIA vem um por inimigo atingido, sem d20.
     * {@code limitada}: a diferença entre os bônus passou do limite e valeu o limite.
     */
    record Lance(int rodada, int lado, int quem, int alvo, int d20Ataque, int ataque, int d20Defesa, int defesa,
                 Desfecho desfecho, int danoNoAlvo, int danoEmQuem, int vidaDoAlvo, int vidaDeQuem,
                 boolean limitada) {}

    record Resultado(int vencedor, int rodadas, boolean peloLimite, int[][] vida, List<Lance> lances) {}

    /** Magias que cada um ainda pode fazer e quanto falta para soltar a que está preparando (zero: não prepara). */
    private record Magia(int[][] restam, int[][] falta) {}

    private record Vez(int lado, int pos, int soma, int iniciativa, int desempate) {}

    static Resultado lutar(List<Lutador> ladoA, List<Lutador> ladoB, Regras regras, IntUnaryOperator dado) {
        List<List<Lutador>> lados = List.of(ladoA, ladoB);
        int[][] vida = {vidas(ladoA), vidas(ladoB)};
        Magia magia = new Magia(new int[][]{magias(ladoA), magias(ladoB)},
                new int[][]{new int[ladoA.size()], new int[ladoB.size()]});
        List<Lance> lances = new ArrayList<>();
        List<Vez> ordem = new ArrayList<>();
        for (int lado = A; lado <= B; lado++) {
            for (int i = 0; i < lados.get(lado).size(); i++) {
                int bonus = lados.get(lado).get(i).iniciativa();
                ordem.add(new Vez(lado, i, dado.applyAsInt(20) + bonus, bonus, dado.applyAsInt(1_000_000)));
            }
        }
        ordem.sort(Comparator.comparingInt(Vez::soma).thenComparingInt(Vez::iniciativa)
                .thenComparingInt(Vez::desempate).reversed());

        for (int rodada = 1; rodada <= regras.rodadas(); rodada++) {
            for (Vez vez : ordem) {
                int[] meus = vida[vez.lado()];
                int[] deles = vida[1 - vez.lado()];
                if (meus[vez.pos()] == 0) {
                    continue;
                }
                Lutador quem = lados.get(vez.lado()).get(vez.pos());
                List<Lutador> outros = lados.get(1 - vez.lado());
                if (!vezDaMagia(rodada, vez, quem, outros, meus, deles, magia, regras, dado, lances)) {
                    int alvo = sortearAlvo(outros, deles, magia.falta()[1 - vez.lado()], dado);
                    Lance golpe = lance(rodada, vez, alvo, quem, outros.get(alvo), meus, deles, regras, dado);
                    lances.add(golpe);
                    testarPreparo(golpe, outros.get(alvo), magia.falta()[1 - vez.lado()], dado, lances);
                }
                boolean ficouA = somar(vida[A]) > 0;
                boolean ficouB = somar(vida[B]) > 0;
                if (!ficouA || !ficouB) {
                    return new Resultado(ficouA ? A : ficouB ? B : EMPATE, rodada, false, vida, lances);
                }
            }
        }
        // Multiplicado em cruz: compara a parte da vida que sobrou sem arredondar
        int maior = Long.compare(somar(vida[A]) * somar(vidas(ladoB)), somar(vida[B]) * somar(vidas(ladoA)));
        return new Resultado(maior > 0 ? A : maior < 0 ? B : EMPATE, regras.rodadas(), true, vida, lances);
    }

    /** Começa, segue preparando ou solta. Devolve falso quando a vez é de golpe comum. */
    private static boolean vezDaMagia(int rodada, Vez vez, Lutador quem, List<Lutador> outros, int[] meus, int[] deles,
                                      Magia magia, Regras regras, IntUnaryOperator dado, List<Lance> lances) {
        int[] falta = magia.falta()[vez.lado()];
        int[] restam = magia.restam()[vez.lado()];
        int eu = vez.pos();
        if (falta[eu] == 0) {
            if (!quem.magico() || regras.dadoMagia() == 0 || restam[eu] == 0) {
                return false;
            }
            restam[eu]--;
            falta[eu] = regras.preparoMagia();
            lances.add(semAlvo(rodada, vez.lado(), eu, Desfecho.COMECA_MAGIA, 0, 0, 0, meus[eu]));
            return true;
        }
        falta[eu]--;
        if (falta[eu] > 0) {
            lances.add(semAlvo(rodada, vez.lado(), eu, Desfecho.PREPARA_MAGIA, 0, 0, 0, meus[eu]));
            return true;
        }
        // 1 dado a cada 2 níveis, arredondando para cima, no mínimo 2; uma rolagem só, para o lado inteiro
        int forca = rolar(List.of(new Dado(Math.max(2, (quem.nivel() + 1) / 2), regras.dadoMagia())), dado);
        for (int i = 0; i < deles.length; i++) {
            if (deles[i] > 0) {
                int dano = Math.max(1, forca - outros.get(i).reducaoMagica());
                deles[i] = Math.max(0, deles[i] - dano);
                // Magia também atrapalha o preparo de quem é atingido
                Lance golpe = new Lance(rodada, vez.lado(), eu, i, 0, 0, 0, 0, Desfecho.SOLTA_MAGIA, dano, 0,
                        deles[i], meus[eu], false);
                lances.add(golpe);
                testarPreparo(golpe, outros.get(i), magia.falta()[1 - vez.lado()], dado, lances);
            }
        }
        return true;
    }

    /** Dano durante o preparo: d20 + ataque contra 10 + dano. Não alcançou, a magia se perde. */
    private static void testarPreparo(Lance golpe, Lutador alvo, int[] falta, IntUnaryOperator dado,
                                      List<Lance> lances) {
        int i = golpe.alvo();
        if (falta[i] == 0 || golpe.danoNoAlvo() == 0) {
            return;
        }
        if (golpe.vidaDoAlvo() == 0) {
            falta[i] = 0;
            return;
        }
        int d20 = dado.applyAsInt(20);
        if (d20 + alvo.ataque() < 10 + golpe.danoNoAlvo()) {
            falta[i] = 0;
            lances.add(semAlvo(golpe.rodada(), 1 - golpe.lado(), i, Desfecho.PERDE_MAGIA, d20, d20 + alvo.ataque(),
                    10 + golpe.danoNoAlvo(), golpe.vidaDoAlvo()));
        }
    }

    private static Lance semAlvo(int rodada, int lado, int quem, Desfecho desfecho, int d20, int soma, int precisa,
                                 int vida) {
        return new Lance(rodada, lado, quem, -1, d20, soma, 0, precisa, desfecho, 0, 0, 0, vida, false);
    }

    /** Caiu em quem prepara magia e há aliado na frente: sorteia mais uma vez, e vale o segundo. */
    private static int sortearAlvo(List<Lutador> outros, int[] vida, int[] falta, IntUnaryOperator dado) {
        int alvo = sortearDePe(vida, dado);
        boolean temFrente = java.util.stream.IntStream.range(0, vida.length)
                .anyMatch(i -> vida[i] > 0 && !outros.get(i).magico());
        return falta[alvo] > 0 && temFrente ? sortearDePe(vida, dado) : alvo;
    }

    private static Lance lance(int rodada, Vez vez, int alvo, Lutador quem, Lutador outro, int[] meus, int[] deles,
                               Regras regras, IntUnaryOperator dado) {
        int d20Ataque = dado.applyAsInt(20);
        int d20Defesa = dado.applyAsInt(20);
        int ataque = d20Ataque + quem.ataque();
        int defesa = d20Defesa + outro.defesa();
        int dosBonus = quem.ataque() - outro.defesa();
        int limite = regras.limiteDiferenca();
        int contada = limite == 0 ? dosBonus : Math.clamp(dosBonus, -limite, limite);
        int diferenca = d20Ataque - d20Defesa + contada;
        // No dano entra só metade, sem a fração; quem acerta continua sendo decidido pela diferença inteira
        int metade = Math.abs(diferenca) / 2;
        int reducao = quem.magico() ? outro.reducaoMagica() : outro.reducaoFisica();
        boolean fatalDeQuem = regras.erroFatal() && d20Ataque == 1;
        boolean fatalDoAlvo = regras.erroFatal() && d20Defesa == 1;
        int noAlvo = 0;
        int emQuem = 0;
        Desfecho desfecho;
        if (fatalDeQuem || fatalDoAlvo) {
            // Cada um toma o dano da arma do outro
            noAlvo = fatalDoAlvo ? 3 * (rolar(quem.arma(), dado) + metade) : 0;
            emQuem = fatalDeQuem ? 3 * (rolar(outro.arma(), dado) + metade) : 0;
            desfecho = fatalDeQuem && fatalDoAlvo ? Desfecho.DOIS_ERROS
                    : fatalDeQuem ? Desfecho.ERRO_FATAL : Desfecho.DESCUIDO_FATAL;
        } else if (regras.superSucesso() && d20Ataque == 20) {
            noAlvo = 2 * Math.max(1, rolar(quem.arma(), dado) + (diferenca > 0 ? metade : 0) - reducao);
            desfecho = Desfecho.SUPER_ACERTO;
        } else if (regras.superSucesso() && d20Defesa == 20) {
            desfecho = Desfecho.SUPER_DEFESA;
        } else if (diferenca > 0) {
            noAlvo = Math.max(1, rolar(quem.arma(), dado) + metade - reducao);
            desfecho = Desfecho.ACERTOU;
        } else {
            desfecho = Desfecho.DEFENDEU;
        }
        deles[alvo] = Math.max(0, deles[alvo] - noAlvo);
        meus[vez.pos()] = Math.max(0, meus[vez.pos()] - emQuem);
        return new Lance(rodada, vez.lado(), vez.pos(), alvo, d20Ataque, ataque, d20Defesa, defesa, desfecho,
                noAlvo, emQuem, deles[alvo], meus[vez.pos()], contada != dosBonus);
    }

    /** Só gasta sorteio quando há escolha. */
    private static int sortearDePe(int[] vida, IntUnaryOperator dado) {
        int[] dePe = java.util.stream.IntStream.range(0, vida.length).filter(i -> vida[i] > 0).toArray();
        return dePe.length == 1 ? dePe[0] : dePe[dado.applyAsInt(dePe.length) - 1];
    }

    private static int rolar(List<Dado> arma, IntUnaryOperator dado) {
        int soma = 0;
        for (Dado d : arma) {
            for (int i = 0; i < d.quantidade(); i++) {
                soma += dado.applyAsInt(d.faces());
            }
        }
        return soma;
    }

    private static int[] vidas(List<Lutador> lado) {
        return lado.stream().mapToInt(Lutador::vida).toArray();
    }

    private static int[] magias(List<Lutador> lado) {
        return lado.stream().mapToInt(Lutador::magias).toArray();
    }

    private static long somar(int[] vida) {
        return Arrays.stream(vida).asLongStream().sum();
    }
}
