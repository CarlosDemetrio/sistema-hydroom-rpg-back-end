package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.service.LiberacaoDePontosService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TravaDePontosRunner implements ApplicationRunner {

    private final LiberacaoDePontosService liberacao;

    @Override
    public void run(ApplicationArguments args) {
        try {
            liberacao.liberarQuemJaPassa();
        } catch (Exception e) {
            log.error("Trava de pontos NÃO conferida, tenta na próxima subida", e);
        }
    }
}
