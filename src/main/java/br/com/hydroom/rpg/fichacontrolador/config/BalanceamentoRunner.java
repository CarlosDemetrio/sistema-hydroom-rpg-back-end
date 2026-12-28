package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.BalanceamentoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Na subida, entrega os valores do balanceamento aos jogos que faltam. Um jogo por transação: a falha de um
 * fica no log, não derruba o servidor nem os outros, e ele é tentado na próxima subida.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BalanceamentoRunner implements ApplicationRunner {

    private final JogoRepository jogoRepository;
    private final BalanceamentoService balanceamento;

    @Override
    public void run(ApplicationArguments args) {
        try {
            for (Long jogoId : jogoRepository.findSemBalanceamento()) {
                try {
                    log.info("Jogo {}: balanceamento entregue, {} ficha(s) cheia(s) preenchida(s)", jogoId,
                            balanceamento.aplicar(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: balanceamento NÃO entregue, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Balanceamento NÃO entregue a nenhum jogo, tenta na próxima subida", e);
        }
    }
}
