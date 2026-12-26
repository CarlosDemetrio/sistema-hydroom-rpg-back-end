package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.repository.NpcEmCenaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.CenaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Na subida, a cena única de antes vira a primeira cena de cada jogo. Um jogo por transação. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CenaUnicaRunner implements ApplicationRunner {

    private final NpcEmCenaRepository cenaRepository;
    private final CenaService cenaService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            for (Long jogoId : cenaRepository.findJogosComLinhaSemCena()) {
                try {
                    cenaService.adotarCenaUnica(jogoId);
                } catch (Exception e) {
                    log.error("Jogo {}: cena única NÃO migrada, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Cenas únicas NÃO migradas, tenta na próxima subida", e);
        }
    }
}
