package br.com.hydroom.rpg.fichacontrolador.service.conflito;

import br.com.hydroom.rpg.fichacontrolador.service.conflito.MotorDeConflito.Dado;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.MotorDeConflito.Desfecho;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.MotorDeConflito.Lutador;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.MotorDeConflito.Regras;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.MotorDeConflito.Resultado;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("BE-121: motor de conflito")
class MotorDeConflitoTest {

    private static final String COMECO = "10,1,10,1,";

    private static Lutador simples(String nome, int iniciativa) {
        return new Lutador(nome, 20, iniciativa, 4, false, 2, 1, 1, List.of(new Dado(1, 6)), 6, 0);
    }

    private static final Lutador A = simples("A", 5);
    private static final Lutador B = simples("B", 0);
    private static final Lutador A_MAGO =
            new Lutador("A", 20, 5, 4, true, 2, 1, 1, List.of(new Dado(1, 6)), 6, 1);

    private static Resultado combinado(List<Lutador> a, List<Lutador> b, Regras regras, String dados) {
        var fila = new ArrayDeque<>(Arrays.stream(dados.split(",")).map(String::trim).map(Integer::valueOf).toList());
        var resultado = MotorDeConflito.lutar(a, b, regras, faces -> fila.pop());
        assertThat(fila).isEmpty();
        return resultado;
    }

    private static Regras regras(int rodadas) {
        return new Regras(true, true, rodadas, 1, 10, 10);
    }

    @ParameterizedTest(name = "{4}")
    @CsvSource(delimiter = '|', value = {
            "10,5,3,5,10      | 20 | 15 | true  | ACERTOU",
            "10,12,5,10       | 20 | 20 | true  | DEFENDEU",
            "20,18,3,5,10     | 20 | 12 | true  | SUPER_ACERTO",
            "10,20,5,10       | 20 | 20 | true  | SUPER_DEFESA",
            "1,10,3,5,10      | 2  | 20 | true  | ERRO_FATAL",
            "10,1,3           | 20 | 0  | true  | DESCUIDO_FATAL",
            "1,1,3,4,5,10     | 5  | 8  | true  | DOIS_ERROS",
            "1,20,3           | 0  | 20 | true  | ERRO_FATAL",
            "20,18,3,5,10     | 20 | 16 | false | ACERTOU"
    })
    void lance(String dados, int vidaA, int vidaB, boolean especiais, Desfecho desfecho) {
        var resultado = combinado(List.of(A), List.of(B), new Regras(especiais, especiais, 1, 1, 10, 10), COMECO + dados);

        assertThat(resultado.lances().getFirst().desfecho()).isEqualTo(desfecho);
        assertThat(resultado.vida()[0][0]).isEqualTo(vidaA);
        assertThat(resultado.vida()[1][0]).isEqualTo(vidaB);
    }

    /** A bate com 100 contra defesa 20; B revida com 4 contra 2 e sempre é defendido pelo d20 baixo. */
    private static Resultado golpeDesigual(int limite, String dados) {
        var forte = new Lutador("A", 200, 5, 100, false, 2, 1, 1, List.of(new Dado(1, 6)), 6, 0);
        var fraco = new Lutador("B", 200, 0, 4, false, 20, 1, 1, List.of(new Dado(1, 6)), 6, 0);
        return combinado(List.of(forte), List.of(fraco), new Regras(true, true, 1, 1, 10, limite), COMECO + dados);
    }

    @Test
    @DisplayName("O limite vale na diferença dos bônus: com ele o d20 ainda defende; sem ele, acerta")
    void limiteDaDiferenca() {
        var limitado = golpeDesigual(10, "5,19,3,12").lances().getFirst();
        assertThat(limitado.desfecho()).isEqualTo(Desfecho.DEFENDEU);
        assertThat(limitado.limitada()).isTrue();
        assertThat(limitado.ataque()).isEqualTo(105);
        assertThat(limitado.defesa()).isEqualTo(39);

        var solto = golpeDesigual(0, "5,19,3,3,12").lances().getFirst();
        assertThat(solto.desfecho()).isEqualTo(Desfecho.ACERTOU);
        assertThat(solto.limitada()).isFalse();
    }

    @Test
    @DisplayName("No dano entra metade da diferença já limitada")
    void limiteNoDano() {
        // Diferença 10: metade 5, mais 3 da arma, menos 1 de redução
        assertThat(golpeDesigual(10, "10,10,3,3,12").lances().getFirst().danoNoAlvo()).isEqualTo(7);
        assertThat(golpeDesigual(0, "10,10,3,3,12").lances().getFirst().danoNoAlvo()).isEqualTo(42);
    }

    @Test
    @DisplayName("Mesma parte da vida no limite é empate")
    void empateNoLimite() {
        var a = new Lutador("A", 15, 5, 4, false, 2, 1, 1, List.of(new Dado(1, 6)), 6, 0);
        var b = new Lutador("B", 12, 0, 4, false, 2, 1, 1, List.of(new Dado(1, 6)), 6, 0);
        // Os dois tomam tudo: cai um de cada lado na mesma vez
        var resultado = combinado(List.of(a), List.of(b), regras(1), COMECO + "1,1,3,4");

        assertThat(resultado.vencedor()).isEqualTo(MotorDeConflito.EMPATE);
        assertThat(resultado.rodadas()).isEqualTo(1);
    }

    @Test
    @DisplayName("Aguenta o golpe, passa no teste e solta")
    void soltaMagia() {
        var r = combinado(List.of(A_MAGO), List.of(B), regras(2), COMECO + "10,5,3,11,5,5,5,5,10");

        assertThat(r.lances()).extracting(MotorDeConflito.Lance::desfecho).containsExactly(
                Desfecho.COMECA_MAGIA, Desfecho.ACERTOU, Desfecho.SOLTA_MAGIA, Desfecho.DEFENDEU);
        assertThat(r.lances().get(2).danoNoAlvo()).isEqualTo(14);
        assertThat(r.vida()[0][0]).isEqualTo(15);
        assertThat(r.vida()[1][0]).isEqualTo(6);
    }

    @Test
    @DisplayName("Falha no teste e perde a magia; sem outra, golpe comum")
    void perdeMagia() {
        var r = combinado(List.of(A_MAGO), List.of(B), regras(2), COMECO + "10,5,3,10,5,10,5,10");

        assertThat(r.lances()).extracting(MotorDeConflito.Lance::desfecho).containsExactly(
                Desfecho.COMECA_MAGIA, Desfecho.ACERTOU, Desfecho.PERDE_MAGIA, Desfecho.DEFENDEU, Desfecho.DEFENDEU);
        assertThat(r.vida()[0][0]).isEqualTo(15);
        assertThat(r.vida()[1][0]).isEqualTo(20);
    }

    @Test
    @DisplayName("Preparo de 2 rodadas continua na segunda")
    void preparoLongo() {
        var r = combinado(List.of(A_MAGO), List.of(B), new Regras(true, true, 2, 2, 10, 10), COMECO + "5,10,5,10");

        assertThat(r.lances()).extracting(MotorDeConflito.Lance::desfecho).containsExactly(
                Desfecho.COMECA_MAGIA, Desfecho.DEFENDEU, Desfecho.PREPARA_MAGIA, Desfecho.DEFENDEU);
        assertThat(r.vida()[0][0]).isEqualTo(20);
        assertThat(r.vida()[1][0]).isEqualTo(20);
    }

    @Test
    @DisplayName("Dado da magia zero: só golpe comum")
    void semMagiaDeGrandePorte() {
        var r = combinado(List.of(A_MAGO), List.of(B), new Regras(true, true, 1, 1, 0, 10), COMECO + "5,10,5,10");

        assertThat(r.lances()).extracting(MotorDeConflito.Lance::desfecho)
                .containsExactly(Desfecho.DEFENDEU, Desfecho.DEFENDEU);
    }

    @Test
    @DisplayName("A magia acerta o lado inteiro com uma rolagem só")
    void ladoInteiro() {
        var r = combinado(List.of(A_MAGO), List.of(B, B), regras(2),
                "10,1,10,1,9,1,5,10,5,10,5,5,5,5,10,5,10");

        assertThat(r.lances()).filteredOn(l -> l.desfecho() == Desfecho.SOLTA_MAGIA)
                .extracting(MotorDeConflito.Lance::danoNoAlvo).containsExactly(14, 14);
        assertThat(r.vida()[1]).containsExactly(6, 6);
    }

    @Test
    @DisplayName("Com aliado na frente o alvo que prepara é sorteado de novo")
    void aliadoNaFrente() {
        var r = combinado(List.of(A_MAGO, A), List.of(B), regras(1), "10,1,9,1,8,1,5,10,1,2,5,10");

        assertThat(r.lances().getLast().alvo()).isEqualTo(1);
    }

    private static IntUnaryOperator semente(long s) {
        var sorteio = new Random(s);
        return faces -> sorteio.nextInt(faces) + 1;
    }

    private static List<Lutador> tres() {
        return IntStream.range(0, 3).mapToObj(i ->
                new Lutador("T" + i, 24, 1, 7, false, 3, 0, 0, List.of(new Dado(1, 3)), 1, 0)).toList();
    }

    private static final Lutador G =
            new Lutador("G", 27, 1, 8, false, 3, 1, 0, List.of(new Dado(1, 10)), 17, 0);
    private static final Lutador M =
            new Lutador("M", 24, 2, 8, true, 2, 0, 1, List.of(new Dado(1, 3)), 17, 3);

    private static int vitoriasDeA(List<Lutador> a, List<Lutador> b) {
        return (int) IntStream.range(0, 1000).filter(s ->
                MotorDeConflito.lutar(a, b, regras(100), semente(s)).vencedor() == MotorDeConflito.A).count();
    }

    @Test
    @DisplayName("Semente 42, 3 contra 3: sempre o mesmo resultado")
    void sementeFixa() {
        var r = MotorDeConflito.lutar(tres(), tres(), regras(100), semente(42));

        assertThat(r.vencedor()).isEqualTo(MotorDeConflito.A);
        assertThat(r.rodadas()).isEqualTo(5);
        assertThat(r.lances()).hasSize(22);
        assertThat(r.vida()[0]).containsExactly(17, 20, 0);
        assertThat(r.vida()[1]).containsExactly(0, 0, 0);
        assertThat(MotorDeConflito.lutar(tres(), tres(), regras(100), semente(42)).lances())
                .isEqualTo(r.lances());
    }

    @Test
    @DisplayName("Semente 42 com magia")
    void sementeComMagia() {
        var r = MotorDeConflito.lutar(List.of(M, G, G), List.of(G, G, G), regras(100), semente(42));

        assertThat(r.vencedor()).isEqualTo(MotorDeConflito.A);
        assertThat(r.rodadas()).isEqualTo(2);
        assertThat(r.lances()).hasSize(10);
        assertThat(r.vida()[0]).containsExactly(20, 24, 27);
        assertThat(r.vida()[1]).containsExactly(0, 0, 0);
        assertThat(r.lances().subList(7, 10)).allSatisfy(l -> {
            assertThat(l.desfecho()).isEqualTo(Desfecho.SOLTA_MAGIA);
            assertThat(l.danoNoAlvo()).isEqualTo(52);
        });
    }

    @Test
    @DisplayName("Em mil sementes o equilíbrio e a força da magia se mantêm")
    void equilibrio() {
        assertThat(vitoriasDeA(tres(), tres())).isBetween(450, 550);
        assertThat(vitoriasDeA(List.of(M, G, G), List.of(G, G, G))).isBetween(800, 950);
        assertThat(vitoriasDeA(List.of(M), List.of(G, G, G))).isLessThanOrEqualTo(250);
        assertThat(vitoriasDeA(List.of(M, G, G), List.of(M, G, G))).isBetween(450, 550);
        assertThat(vitoriasDeA(List.of(M, M, M), List.of(M, M, M))).isBetween(450, 550);
    }
}
