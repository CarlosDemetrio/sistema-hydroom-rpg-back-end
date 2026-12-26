package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Repassadores da lista: endereços pelo nome")
class RepassadoresConfiaveisTest {

    private final AtomicLong agora = new AtomicLong(100_000);
    private final AtomicInteger consultas = new AtomicInteger();
    private final AtomicReference<String[]> dns = new AtomicReference<>(new String[]{"10.0.0.1", "fd00::1"});

    private RepassadoresConfiaveis novo() {
        return new RepassadoresConfiaveis(List.of("porteiro"), nome -> {
            consultas.incrementAndGet();
            String[] atual = dns.get();
            if (atual == null) {
                throw new UnknownHostException(nome);
            }
            InetAddress[] saida = new InetAddress[atual.length];
            for (int i = 0; i < atual.length; i++) {
                saida[i] = InetAddress.ofLiteral(atual[i]);
            }
            return saida;
        }, agora::get);
    }

    @Test
    @DisplayName("Vale por IPv4 e IPv6, comparando o endereço e não o texto")
    void doisEnderecos() {
        var repassadores = novo();

        assertThat(repassadores.confiavel("10.0.0.1")).isTrue();
        assertThat(repassadores.confiavel("fd00:0:0:0:0:0:0:1%eth0")).isTrue();
        assertThat(repassadores.confiavel("::ffff:10.0.0.1")).isTrue();
        assertThat(repassadores.confiavel("10.0.0.2")).isFalse();
        assertThat(repassadores.confiavel("nome-qualquer")).isFalse();
        assertThat(repassadores.confiavel(null)).isFalse();
    }

    @Test
    @DisplayName("DNS falhou: vale o último resultado; sem nenhum, ninguém")
    void falhaMantemOUltimo() {
        var repassadores = novo();
        dns.set(null);
        agora.addAndGet(20_000);

        assertThat(repassadores.confiavel("10.0.0.9")).isFalse();
        assertThat(repassadores.confiavel("10.0.0.1")).isTrue();
        assertThat(novo().confiavel("10.0.0.1")).isFalse();
    }

    @Test
    @DisplayName("Trocou de endereço: a consulta nova vem antes de recusar")
    void trocouDeEndereco() {
        var repassadores = novo();
        dns.set(new String[]{"10.0.0.7"});
        agora.addAndGet(1_000);

        assertThat(repassadores.confiavel("10.0.0.7")).isTrue();
        assertThat(repassadores.confiavel("10.0.0.1")).isFalse();
    }

    @Test
    @DisplayName("Muitos desconhecidos: uma consulta por segundo; conhecido não consulta por 10 s")
    void poucasConsultas() {
        var repassadores = novo();
        for (int i = 0; i < 200; i++) {
            repassadores.confiavel("10.0.0.1");
            repassadores.confiavel("192.0.2." + i);
        }
        assertThat(consultas).hasValue(1);

        agora.addAndGet(1_000);
        for (int i = 0; i < 200; i++) {
            repassadores.confiavel("192.0.2." + i);
        }
        assertThat(consultas).hasValue(2);
    }

    @Test
    @DisplayName("Passa pelo cache de DNS do Java: porteiro recriado é aceito em segundos")
    void passaPeloCacheDoJava(@TempDir Path pasta) throws Exception {
        Path hosts = Files.writeString(pasta.resolve("hosts"), "10.0.0.1 porteiro\n");
        var processo = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djdk.net.hosts.file=" + hosts, "-cp", System.getProperty("java.class.path"),
                Recriado.class.getName(), hosts.toString()).redirectErrorStream(true).start();
        String saida = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(processo.waitFor(30, TimeUnit.SECONDS)).isTrue();
        assertThat(saida).contains("antes=true depois=true");
    }

    /** Roda numa JVM própria: o arquivo de hosts e a validade do cache valem para o processo todo. */
    static class Recriado {
        public static void main(String[] args) throws Exception {
            RepassadoresConfiaveis.ajustarCacheDeDns("porteiro");
            var repassadores = new RepassadoresConfiaveis(List.of("porteiro"));
            boolean antes = repassadores.confiavel("10.0.0.1");
            Files.writeString(Path.of(args[0]), "10.0.0.2 porteiro\n");
            Thread.sleep(2_500);
            System.out.println("antes=" + antes + " depois=" + repassadores.confiavel("10.0.0.2"));
        }
    }
}
