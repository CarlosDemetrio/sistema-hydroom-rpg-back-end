package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * Canais SSE abertos, por e-mail: uma pessoa pode ter vários (celular e computador). Ficam na
 * memória, então vale para uma instância só. Todo envio sai por um fio próprio.
 */
@Slf4j
@Component
// Serializado fora de um retorno de controller: na imagem nativa precisa ser declarado
@RegisterReflectionForBinding(Evento.class)
public class CanalEventos {

    /** Menor que o limite de uma requisição no provedor; o navegador reabre sozinho. */
    private static final Duration DURACAO = Duration.ofMinutes(55);
    private static final int SEGUNDOS_ENTRE_PULSOS = 25;
    /** Um front reabrindo em laço não acumula canais: passando disto, sai o mais antigo. */
    private static final int CANAIS_POR_CONTA = 10;

    /** A sessão distingue os aparelhos da mesma pessoa. */
    private record Canal(String sessao, SseEmitter saida) {
    }

    private final Map<String, List<Canal>> abertos = new ConcurrentHashMap<>();
    /** Quando caiu o último canal de cada conta. */
    private final Map<String, Instant> caiuEm = new ConcurrentHashMap<>();
    private final ScheduledExecutorService fio = new ScheduledThreadPoolExecutor(1, tarefa -> {
        Thread thread = new Thread(tarefa, "eventos-sse");
        thread.setDaemon(true);
        return thread;
    });

    public CanalEventos() {
        fio.scheduleWithFixedDelay(this::pulsar, SEGUNDOS_ENTRE_PULSOS, SEGUNDOS_ENTRE_PULSOS, TimeUnit.SECONDS);
    }

    public SseEmitter abrir(String email, String sessao) {
        SseEmitter saida = new SseEmitter(DURACAO.toMillis());
        Canal canal = new Canal(sessao, saida);
        saida.onCompletion(() -> remover(email, canal));
        saida.onError(erro -> remover(email, canal));
        saida.onTimeout(saida::complete);
        // Antes de entrar no mapa: o primeiro pulso sai na thread da requisição, que entrega os
        // cabeçalhos e grava a sessão sem ocupar o fio de envio à espera de conexão do pool.
        mandarPulso(email, canal);
        List<Canal> sobrando = new ArrayList<>();
        abertos.compute(email, (chave, canais) -> {
            List<Canal> atuais = canais != null ? canais : new CopyOnWriteArrayList<>();
            atuais.add(canal);
            while (atuais.size() > CANAIS_POR_CONTA) {
                sobrando.add(atuais.removeFirst());
            }
            return atuais;
        });
        caiuEm.remove(email);
        // Fora do compute: encerrar chama de volta o remover, que mexe no mesmo mapa
        sobrando.forEach(antigo -> antigo.saida().complete());
        return saida;
    }

    /** Para as métricas. */
    public int conexoesAbertas() {
        return abertos.values().stream().mapToInt(List::size).sum();
    }

    /** Quem tem canal aberto agora. Para as métricas, que só publicam a contagem. */
    public Set<String> conectados() {
        return Set.copyOf(abertos.keySet());
    }

    /** Sem canal há pelo menos {@code tempo}. A tela escondida fecha o canal em 30 s: por isso há folga. */
    public boolean foraHa(String email, Duration tempo) {
        if (abertos.containsKey(email)) {
            return false;
        }
        Instant caiu = caiuEm.get(email);
        return caiu == null || caiu.isBefore(Instant.now().minus(tempo));
    }

    void enviar(Collection<String> emails, Evento evento) {
        try {
            fio.execute(() -> emails.forEach(email -> abertos.getOrDefault(email, List.of())
                    .forEach(canal -> mandar(email, canal, SseEmitter.event().data(evento, MediaType.APPLICATION_JSON)))));
        } catch (RejectedExecutionException encerrando) {
            log.debug("Servidor encerrando: evento {} descartado", evento.tipo());
        }
    }

    /** Quantas destas pessoas, fora {@code menos}, têm ao menos um canal aberto. */
    int quantosConectados(Collection<String> emails, String menos) {
        return (int) emails.stream().filter(email -> !email.equals(menos) && abertos.containsKey(email)).count();
    }

    /** Encerra os canais da pessoa. No fio de envio: o que já estava na fila sai antes. */
    void desconectar(String email) {
        encerrar(email, canal -> true);
    }

    /** Saiu da conta neste aparelho: os outros continuam. */
    public void desconectarSessao(String email, String sessao) {
        encerrar(email, canal -> canal.sessao().equals(sessao));
    }

    private void encerrar(String email, Predicate<Canal> quais) {
        try {
            fio.execute(() -> abertos.getOrDefault(email, List.of()).stream().filter(quais)
                    .forEach(canal -> canal.saida().complete()));
        } catch (RejectedExecutionException encerrando) {
            log.debug("Servidor encerrando: canais já estão sendo fechados");
        }
    }

    private void pulsar() {
        abertos.forEach((email, canais) -> canais.forEach(canal -> mandarPulso(email, canal)));
    }

    private void mandarPulso(String email, Canal canal) {
        // O comentário mantém a conexão; o dado é o que o JavaScript consegue ver.
        mandar(email, canal, SseEmitter.event().comment("ok").data(Evento.pulso(), MediaType.APPLICATION_JSON));
    }

    /** Falha de envio só descarta o canal: nunca chega a quem gravou. */
    private void mandar(String email, Canal canal, SseEmitter.SseEventBuilder mensagem) {
        try {
            canal.saida().send(mensagem);
        } catch (IOException fechado) {
            // O contêiner já sabe que a conexão caiu e encerra a requisição.
            remover(email, canal);
        } catch (RuntimeException falha) {
            // Sem encerrar, a conexão ficaria aberta e muda.
            remover(email, canal);
            canal.saida().completeWithError(falha);
        }
    }

    private void remover(String email, Canal canal) {
        abertos.computeIfPresent(email, (chave, canais) -> {
            canais.remove(canal);
            if (canais.isEmpty()) {
                caiuEm.put(email, Instant.now());
                return null;
            }
            return canais;
        });
    }

    /** Antes de o servidor esperar as requisições em andamento: senão os canais o prendem. */
    @EventListener(ContextClosedEvent.class)
    void fecharTodos() {
        abertos.values().forEach(canais -> canais.forEach(canal -> canal.saida().complete()));
        abertos.clear();
    }

    @PreDestroy
    void encerrar() {
        fio.shutdownNow();
    }
}
