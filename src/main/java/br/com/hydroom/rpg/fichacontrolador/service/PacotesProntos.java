package br.com.hydroom.rpg.fichacontrolador.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * Pacotes de regras já escritos em JSON, na memória do servidor. A chave leva os segredos inteiros
 * de quem pede: o que um jogador recebe nunca é servido a quem tem outros. Quem pede tem a permissão
 * conferida antes de chegar aqui.
 */
@Component
public class PacotesProntos {

    private static final String MESTRE = "MESTRE";

    /**
     * Os segredos são os Insólitus que a pessoa vê; os itens, os que ela conhece por ter num jogo que
     * esconde os demais. Os dois em ordem crescente e vazios para o Mestre.
     */
    public record Chave(Long jogoId, Long versao, String papel, List<Long> segredos, List<Long> itens) {

        public Chave(Long jogoId, Long versao, String papel, List<Long> segredos) {
            this(jogoId, versao, papel, segredos, List.of());
        }

        public boolean mestre() {
            return MESTRE.equals(papel);
        }

        /** Jogador com segredo ou item só dele tem pacote só dele: nunca vai para um guardado comum. */
        public boolean pessoal() {
            return !segredos.isEmpty() || !itens.isEmpty();
        }

        private String grupo() {
            return mestre() ? MESTRE : pessoal() ? "PESSOAL" : "JOGADOR";
        }
    }

    /** O corpo não é alterado por quem o recebe. */
    public record Pronto(byte[] corpo, String selo) {}

    private final long teto;
    private final Duration espera;
    private final Map<Chave, Pronto> guardados = new LinkedHashMap<>(16, 0.75f, true);
    private final Map<Chave, CompletableFuture<Pronto>> emMontagem = new ConcurrentHashMap<>();
    private long bytes;

    @Autowired
    public PacotesProntos(@Value("${app.cache.servidor-mb:32}") long megabytes) {
        this(megabytes * 1024 * 1024, Duration.ofSeconds(10));
    }

    PacotesProntos(long teto, Duration espera) {
        this.teto = teto;
        this.espera = espera;
    }

    /** O guardado, ou o montado agora, na thread de quem pede. Uma montagem por chave. */
    public Pronto buscar(Chave chave, Supplier<byte[]> montar) {
        if (teto <= 0) {
            return pronto(chave, montar.get());
        }
        Pronto guardado = guardado(chave);
        if (guardado != null) {
            return guardado;
        }
        CompletableFuture<Pronto> minha = new CompletableFuture<>();
        CompletableFuture<Pronto> outra = emMontagem.putIfAbsent(chave, minha);
        if (outra != null) {
            return esperar(outra, chave, montar);
        }
        try {
            // Quem montou pode ter terminado entre a consulta e a reserva
            Pronto feito = guardado(chave);
            if (feito == null) {
                feito = guardar(chave, pronto(chave, montar.get()));
            }
            minha.complete(feito);
            return feito;
        } catch (Throwable falha) {
            minha.completeExceptionally(falha);
            throw falha;
        } finally {
            emMontagem.remove(chave, minha);
        }
    }

    public synchronized void limpar() {
        guardados.clear();
        bytes = 0;
    }

    /** 16 hexadecimais do SHA-256. */
    public static String resumo(byte[] dados) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados), 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String resumo(String texto) {
        return resumo(texto.getBytes(StandardCharsets.UTF_8));
    }

    private Pronto esperar(CompletableFuture<Pronto> outra, Chave chave, Supplier<byte[]> montar) {
        try {
            return outra.get(espera.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            // A outra falhou ou demorou: esta monta sozinha
        }
        return guardar(chave, pronto(chave, montar.get()));
    }

    private Pronto pronto(Chave chave, byte[] corpo) {
        return new Pronto(corpo, chave.grupo() + "-" + chave.versao() + "-" + resumo(corpo));
    }

    private synchronized Pronto guardado(Chave chave) {
        return guardados.get(chave);
    }

    private synchronized Pronto guardar(Chave chave, Pronto pronto) {
        if (pronto.corpo().length > teto) {
            return pronto;
        }
        // As versões mais velhas do mesmo jogo ninguém mais pede
        var todos = guardados.entrySet().iterator();
        while (todos.hasNext()) {
            var item = todos.next();
            Chave outra = item.getKey();
            if (outra.jogoId().equals(chave.jogoId()) && outra.versao() < chave.versao()) {
                bytes -= item.getValue().corpo().length;
                todos.remove();
            }
        }
        Pronto anterior = guardados.put(chave, pronto);
        bytes += pronto.corpo().length - (anterior == null ? 0 : anterior.corpo().length);
        // Do menos usado para o mais usado
        var antigos = guardados.values().iterator();
        while (bytes > teto) {
            bytes -= antigos.next().corpo().length;
            antigos.remove();
        }
        return pronto;
    }
}
