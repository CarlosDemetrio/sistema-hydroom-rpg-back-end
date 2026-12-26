package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos.Chave;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos.Pronto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Memória dos pacotes prontos")
class PacotesProntosTest {

    private final AtomicInteger montagens = new AtomicInteger();

    private static Chave chave(long jogo, long versao, Long... segredos) {
        return new Chave(jogo, versao, "JOGADOR", List.of(segredos));
    }

    private Supplier<byte[]> corpo(int tamanho) {
        return () -> {
            montagens.incrementAndGet();
            return new byte[tamanho];
        };
    }

    private static PacotesProntos memoria(long teto) {
        return new PacotesProntos(teto, Duration.ofSeconds(10));
    }

    private int montagensAoPedir(PacotesProntos memoria, Chave chave, int tamanho) {
        int antes = montagens.get();
        memoria.buscar(chave, corpo(tamanho));
        return montagens.get() - antes;
    }

    @Test
    @DisplayName("Monta uma vez por chave; segredos diferentes são chaves diferentes")
    void porChave() {
        var memoria = memoria(1000);
        assertThat(montagensAoPedir(memoria, chave(1, 1), 10)).isEqualTo(1);
        assertThat(montagensAoPedir(memoria, chave(1, 1), 10)).isZero();
        assertThat(montagensAoPedir(memoria, chave(1, 1, 7L), 10)).isEqualTo(1);
        assertThat(montagensAoPedir(memoria, chave(1, 1, 8L), 10)).isEqualTo(1);
        assertThat(montagensAoPedir(memoria, new Chave(1L, 1L, "MESTRE", List.of()), 10)).isEqualTo(1);
    }

    @Test
    @DisplayName("O selo diz o grupo, a versão e o resumo do conteúdo")
    void selo() {
        var memoria = memoria(1000);
        assertThat(memoria.buscar(chave(1, 42), corpo(3)).selo()).matches("JOGADOR-42-[0-9a-f]{16}");
        assertThat(memoria.buscar(chave(1, 42, 9L), corpo(3)).selo()).startsWith("PESSOAL-42-");
        assertThat(memoria.buscar(new Chave(1L, 42L, "MESTRE", List.of()), corpo(3)).selo())
                .startsWith("MESTRE-42-");
        assertThat(memoria.buscar(chave(2, 42), corpo(4)).selo())
                .isNotEqualTo(memoria.buscar(chave(1, 42), corpo(3)).selo());
    }

    @Test
    @DisplayName("Passando do teto, sai o menos usado")
    void menosUsadoSai() {
        var memoria = memoria(100);
        memoria.buscar(chave(1, 1), corpo(40));
        memoria.buscar(chave(2, 1), corpo(40));
        memoria.buscar(chave(1, 1), corpo(40));
        memoria.buscar(chave(3, 1), corpo(40));

        assertThat(montagensAoPedir(memoria, chave(1, 1), 40)).isZero();
        assertThat(montagensAoPedir(memoria, chave(3, 1), 40)).isZero();
        assertThat(montagensAoPedir(memoria, chave(2, 1), 40)).isEqualTo(1);
    }

    @Test
    @DisplayName("Pacote maior que o teto é entregue e não guardado; com 0 nada é guardado")
    void maiorQueOTeto() {
        var memoria = memoria(100);
        memoria.buscar(chave(1, 1), corpo(40));
        assertThat(memoria.buscar(chave(2, 1), corpo(101)).corpo()).hasSize(101);
        assertThat(montagensAoPedir(memoria, chave(2, 1), 101)).isEqualTo(1);
        assertThat(montagensAoPedir(memoria, chave(1, 1), 40)).isZero();

        var desligada = memoria(0);
        desligada.buscar(chave(1, 1), corpo(1));
        assertThat(montagensAoPedir(desligada, chave(1, 1), 1)).isEqualTo(1);
    }

    @Test
    @DisplayName("Guardar uma versão tira as mais velhas do mesmo jogo")
    void versoesVelhasSaem() {
        var memoria = memoria(1000);
        memoria.buscar(chave(1, 1), corpo(1));
        memoria.buscar(chave(1, 1, 5L), corpo(1));
        memoria.buscar(chave(2, 1), corpo(1));
        memoria.buscar(chave(1, 2), corpo(1));

        assertThat(montagensAoPedir(memoria, chave(2, 1), 1)).isZero();
        assertThat(montagensAoPedir(memoria, chave(1, 1), 1)).isEqualTo(1);
        assertThat(montagensAoPedir(memoria, chave(1, 1, 5L), 1)).isEqualTo(1);
    }

    @Test
    @DisplayName("A falha não fica guardada")
    void falhaNaoFica() {
        var memoria = memoria(1000);
        assertThatThrownBy(() -> memoria.buscar(chave(1, 1), () -> {
            throw new IllegalStateException("banco caiu");
        })).hasMessage("banco caiu");

        assertThat(montagensAoPedir(memoria, chave(1, 1), 1)).isEqualTo(1);
        assertThat(montagensAoPedir(memoria, chave(1, 1), 1)).isZero();
    }

    @Test
    @DisplayName("Dez pedidos juntos com a memória vazia: uma montagem, na thread de quem chegou primeiro")
    void dezJuntos() throws Exception {
        var memoria = memoria(1000);
        var montando = new CountDownLatch(1);
        var soltar = new CountDownLatch(1);
        var threads = Executors.newFixedThreadPool(10);
        try {
            Supplier<byte[]> lenta = () -> {
                montagens.incrementAndGet();
                montando.countDown();
                esperar(soltar);
                return new byte[]{1};
            };
            List<Future<Pronto>> pedidos = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                pedidos.add(threads.submit(() -> memoria.buscar(chave(1, 1), lenta)));
            }
            esperar(montando);
            Thread.sleep(200);
            soltar.countDown();

            var selos = new ArrayList<String>();
            for (var pedido : pedidos) {
                selos.add(pedido.get(5, TimeUnit.SECONDS).selo());
            }
            assertThat(selos).containsOnly(selos.getFirst());
            assertThat(montagens).hasValue(1);
        } finally {
            soltar.countDown();
            threads.shutdownNow();
        }
    }

    @Test
    @DisplayName("Quem espera demais, ou pega uma montagem que falhou, monta sozinho")
    void esperaTemLimite() throws Exception {
        var memoria = new PacotesProntos(1000, Duration.ofMillis(50));
        var montando = new CountDownLatch(1);
        var soltar = new CountDownLatch(1);
        var threads = Executors.newSingleThreadExecutor();
        try {
            var primeira = threads.submit(() -> memoria.buscar(chave(1, 1), () -> {
                montando.countDown();
                esperar(soltar);
                throw new IllegalStateException("demorou e falhou");
            }));
            esperar(montando);

            assertThat(memoria.buscar(chave(1, 1), corpo(1)).corpo()).hasSize(1);
            assertThat(montagens).hasValue(1);
            soltar.countDown();
            assertThatThrownBy(() -> primeira.get(5, TimeUnit.SECONDS)).hasMessageContaining("demorou e falhou");
            assertThat(montagensAoPedir(memoria, chave(1, 1), 1)).isZero();
        } finally {
            soltar.countDown();
            threads.shutdownNow();
        }
    }

    private static void esperar(CountDownLatch sinal) {
        try {
            assertThat(sinal.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
