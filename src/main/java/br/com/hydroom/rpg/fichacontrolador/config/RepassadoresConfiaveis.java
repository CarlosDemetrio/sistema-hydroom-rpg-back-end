package br.com.hydroom.rpg.fichacontrolador.config;

import lombok.extern.slf4j.Slf4j;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.Security;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;

/** Os endereços atuais dos repassadores da lista, consultados pelo nome. */
@Slf4j
public class RepassadoresConfiaveis {

    private static final long VALIDADE_MS = Duration.ofSeconds(10).toMillis();
    private static final long ENTRE_CONSULTAS_MS = Duration.ofSeconds(1).toMillis();
    private static final long ESPERA_MS = Duration.ofSeconds(1).toMillis();

    public interface Consulta {
        InetAddress[] enderecos(String nome) throws UnknownHostException;
    }

    private final List<String> nomes;
    private final Consulta consulta;
    private final LongSupplier relogio;
    private final Map<String, Set<InetAddress>> porNome = new ConcurrentHashMap<>();
    private volatile Set<InetAddress> atuais = Set.of();
    private volatile long consultadoEm;
    private CompletableFuture<Void> emAndamento;

    public RepassadoresConfiaveis(List<String> nomes) {
        this(nomes, InetAddress::getAllByName, () -> System.nanoTime() / 1_000_000);
    }

    RepassadoresConfiaveis(List<String> nomes, Consulta consulta, LongSupplier relogio) {
        this.nomes = List.copyOf(nomes);
        this.consulta = consulta;
        this.relogio = relogio;
        this.consultadoEm = relogio.getAsLong() - VALIDADE_MS;
        esperar(consultar(0));
    }

    public static List<String> nomes(String lista) {
        return lista == null ? List.of()
                : Arrays.stream(lista.split(",")).map(String::trim).filter(n -> !n.isEmpty()).toList();
    }

    /**
     * O Java guarda cada consulta por 30 s. Com lista preenchida, baixa para 1 s; só vale se chamado
     * antes da primeira consulta de nome do processo.
     */
    public static void ajustarCacheDeDns(String lista) {
        if (!nomes(lista).isEmpty()) {
            Security.setProperty("networkaddress.cache.ttl", "1");
            Security.setProperty("networkaddress.cache.negative.ttl", "1");
        }
    }

    public boolean confiavel(String remoto) {
        if (remoto == null) {
            return false;
        }
        InetAddress endereco;
        try {
            endereco = InetAddress.ofLiteral(remoto.split("%", 2)[0]);
        } catch (IllegalArgumentException naoEEndereco) {
            return false;
        }
        if (atuais.contains(endereco)) {
            // Conhecido não espera: a renovação corre por fora
            if (relogio.getAsLong() - consultadoEm >= VALIDADE_MS) {
                consultar(VALIDADE_MS);
            }
            return true;
        }
        esperar(consultar(ENTRE_CONSULTAS_MS));
        return atuais.contains(endereco);
    }

    /** A consulta em andamento, ou uma nova se a última começou há tempo bastante; senão nulo. */
    private synchronized CompletableFuture<Void> consultar(long intervalo) {
        if (emAndamento != null && !emAndamento.isDone()) {
            return emAndamento;
        }
        long agora = relogio.getAsLong();
        if (agora - consultadoEm < intervalo) {
            return null;
        }
        consultadoEm = agora;
        emAndamento = CompletableFuture.runAsync(this::resolver, tarefa -> Thread.ofVirtual().start(tarefa));
        return emAndamento;
    }

    private void resolver() {
        for (String nome : nomes) {
            try {
                porNome.put(nome, Set.of(consulta.enderecos(nome)));
            } catch (UnknownHostException | RuntimeException falha) {
                log.warn("Repassador '{}' sem resposta do DNS; vale o último resultado ({})",
                        nome, porNome.getOrDefault(nome, Set.of()).size());
            }
        }
        atuais = porNome.values().stream().flatMap(Set::stream).collect(Collectors.toUnmodifiableSet());
    }

    private static void esperar(CompletableFuture<Void> consulta) {
        if (consulta == null) {
            return;
        }
        try {
            consulta.get(ESPERA_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            log.warn("Consulta dos repassadores demorou ou falhou");
        }
    }
}
