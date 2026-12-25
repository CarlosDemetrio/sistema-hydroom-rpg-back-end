package br.com.hydroom.rpg.fichacontrolador.service.metricas;

import br.com.hydroom.rpg.fichacontrolador.config.PortaDeMetricas;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Medidas da ficha. O que vem do banco é lido em segundo plano, no máximo uma vez por minuto, e
 * só com a porta de métricas ligada: ler as métricas nunca consulta o banco nem espera o pool.
 */
@Slf4j
@Component
public class MedidasDaFicha {

    private static final int SEGUNDOS_ENTRE_LEITURAS = 60;

    private final CanalEventos canal;
    private final UsuarioRepository usuarios;
    private final JogoParticipanteRepository participantes;
    private final PortaDeMetricas porta;

    private volatile double contasPendentes = Double.NaN;
    private volatile double jogosConectados = Double.NaN;
    private ScheduledExecutorService fio;

    public MedidasDaFicha(MeterRegistry registro, CanalEventos canal, UsuarioRepository usuarios,
                          JogoParticipanteRepository participantes, PortaDeMetricas porta) {
        this.canal = canal;
        this.usuarios = usuarios;
        this.participantes = participantes;
        this.porta = porta;

        Gauge.builder("ficha.sse.conexoes", canal, CanalEventos::conexoesAbertas)
                .description("Conexões de tempo real abertas").register(registro);
        Gauge.builder("ficha.jogos.conectados", this, m -> m.jogosConectados)
                .description("Jogos com ao menos um participante aprovado conectado").register(registro);
        Gauge.builder("ficha.contas.pendentes", this, m -> m.contasPendentes)
                .description("Contas esperando aprovação").register(registro);
        // Aparecem em zero desde a partida, e não só depois do primeiro caso
        for (Medidas.Calculo tipo : Medidas.Calculo.values()) {
            registro.counter(Medidas.FALHAS_DE_CALCULO, "tipo", tipo.name().toLowerCase());
        }
        for (Medidas.Envio resultado : Medidas.Envio.values()) {
            registro.counter(Medidas.ENVIOS_DE_IMAGEM, "resultado", resultado.name().toLowerCase());
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    void comecar() {
        if (!porta.ligada()) {
            return;
        }
        fio = Executors.newSingleThreadScheduledExecutor(tarefa -> {
            Thread thread = new Thread(tarefa, "metricas");
            thread.setDaemon(true);
            return thread;
        });
        fio.scheduleWithFixedDelay(this::atualizar, 0, SEGUNDOS_ENTRE_LEITURAS, TimeUnit.SECONDS);
    }

    public void atualizar() {
        try {
            contasPendentes = usuarios.countByStatus(UsuarioStatus.PENDENTE);
            Set<String> conectados = canal.conectados();
            jogosConectados = conectados.isEmpty()
                    ? 0 : participantes.contarJogosDe(conectados, StatusParticipante.APROVADO);
        } catch (RuntimeException falha) {
            contasPendentes = Double.NaN;
            jogosConectados = Double.NaN;
            // Só o tipo: a mensagem do banco pode trazer a linha, com e-mail
            log.warn("Métricas do banco não lidas: {}", falha.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void encerrar() {
        if (fio != null) {
            fio.shutdownNow();
        }
    }
}
