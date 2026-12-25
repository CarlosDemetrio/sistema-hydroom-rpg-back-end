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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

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

    private final Map<String, List<SseEmitter>> abertos = new ConcurrentHashMap<>();
    private final ScheduledExecutorService fio = new ScheduledThreadPoolExecutor(1, tarefa -> {
        Thread thread = new Thread(tarefa, "eventos-sse");
        thread.setDaemon(true);
        return thread;
    });

    public CanalEventos() {
        fio.scheduleWithFixedDelay(this::pulsar, SEGUNDOS_ENTRE_PULSOS, SEGUNDOS_ENTRE_PULSOS, TimeUnit.SECONDS);
    }

    public SseEmitter abrir(String email) {
        SseEmitter canal = new SseEmitter(DURACAO.toMillis());
        canal.onCompletion(() -> remover(email, canal));
        canal.onError(erro -> remover(email, canal));
        canal.onTimeout(canal::complete);
        // Antes de entrar no mapa: o primeiro pulso sai na thread da requisição, que entrega os
        // cabeçalhos e grava a sessão sem ocupar o fio de envio à espera de conexão do pool.
        mandarPulso(email, canal);
        List<SseEmitter> sobrando = new ArrayList<>();
        abertos.compute(email, (chave, canais) -> {
            List<SseEmitter> atuais = canais != null ? canais : new CopyOnWriteArrayList<>();
            atuais.add(canal);
            while (atuais.size() > CANAIS_POR_CONTA) {
                sobrando.add(atuais.removeFirst());
            }
            return atuais;
        });
        // Fora do compute: encerrar chama de volta o remover, que mexe no mesmo mapa
        sobrando.forEach(SseEmitter::complete);
        return canal;
    }

    void enviar(Collection<String> emails, Evento evento) {
        try {
            fio.execute(() -> emails.forEach(email -> abertos.getOrDefault(email, List.of())
                    .forEach(canal -> mandar(email, canal, SseEmitter.event().data(evento, MediaType.APPLICATION_JSON)))));
        } catch (RejectedExecutionException encerrando) {
            log.debug("Servidor encerrando: evento {} descartado", evento.tipo());
        }
    }

    /** Encerra os canais da pessoa. No fio de envio: o que já estava na fila sai antes. */
    void desconectar(String email) {
        try {
            fio.execute(() -> abertos.getOrDefault(email, List.of()).forEach(SseEmitter::complete));
        } catch (RejectedExecutionException encerrando) {
            log.debug("Servidor encerrando: canais já estão sendo fechados");
        }
    }

    private void pulsar() {
        abertos.forEach((email, canais) -> canais.forEach(canal -> mandarPulso(email, canal)));
    }

    private void mandarPulso(String email, SseEmitter canal) {
        // O comentário mantém a conexão; o dado é o que o JavaScript consegue ver.
        mandar(email, canal, SseEmitter.event().comment("ok").data(Evento.pulso(), MediaType.APPLICATION_JSON));
    }

    /** Falha de envio só descarta o canal: nunca chega a quem gravou. */
    private void mandar(String email, SseEmitter canal, SseEmitter.SseEventBuilder mensagem) {
        try {
            canal.send(mensagem);
        } catch (IOException fechado) {
            // O contêiner já sabe que a conexão caiu e encerra a requisição.
            remover(email, canal);
        } catch (RuntimeException falha) {
            // Sem encerrar, a conexão ficaria aberta e muda.
            remover(email, canal);
            canal.completeWithError(falha);
        }
    }

    private void remover(String email, SseEmitter canal) {
        abertos.computeIfPresent(email, (chave, canais) -> {
            canais.remove(canal);
            return canais.isEmpty() ? null : canais;
        });
    }

    /** Antes de o servidor esperar as requisições em andamento: senão os canais o prendem. */
    @EventListener(ContextClosedEvent.class)
    void fecharTodos() {
        abertos.values().forEach(canais -> canais.forEach(SseEmitter::complete));
        abertos.clear();
    }

    @PreDestroy
    void encerrar() {
        fio.shutdownNow();
    }
}
