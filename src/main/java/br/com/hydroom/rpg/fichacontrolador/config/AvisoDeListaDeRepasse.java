package br.com.hydroom.rpg.fichacontrolador.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Lembrete na subida de quem lê cabeçalhos de repasse sem ter configurado a lista. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AvisoDeListaDeRepasse {

    private final Environment ambiente;

    @EventListener(ApplicationReadyEvent.class)
    public void avisar() {
        String estrategia = ambiente.getProperty("server.forward-headers-strategy", "none");
        if (!estrategia.equalsIgnoreCase("none")
                && RepassadoresConfiaveis.nomes(ambiente.getProperty("app.proxy.confiaveis")).isEmpty()) {
            log.warn("app.proxy.confiaveis não foi configurada");
        }
    }
}
