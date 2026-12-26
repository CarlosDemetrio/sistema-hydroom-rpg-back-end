package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ConteudoProntoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Na subida, entrega aos jogos que faltam as habilidades prontas e depois as classes de raça. Um jogo por
 * transação: a falha de um fica no log, não derruba o servidor nem os outros, e ele é tentado na próxima
 * subida. A falha de uma parte não impede a outra.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConteudoProntoRunner implements ApplicationRunner {

    private final JogoRepository jogoRepository;
    private final ConteudoProntoService conteudo;

    @Override
    public void run(ApplicationArguments args) {
        try {
            for (Long jogoId : jogoRepository.findSemHabilidadesProntas()) {
                try {
                    log.info("Jogo {}: {} habilidade(s) pronta(s) entregue(s)", jogoId,
                            conteudo.entregarHabilidades(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: habilidades prontas NÃO entregues, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Habilidades prontas NÃO entregues a nenhum jogo, tenta na próxima subida", e);
        }
        try {
            for (Long jogoId : jogoRepository.findSemClassesRaciaisProntas()) {
                try {
                    log.info("Jogo {}: {} classe(s) de raça entregue(s)", jogoId,
                            conteudo.entregarClassesRaciais(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: classes de raça NÃO entregues, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Classes de raça NÃO entregues a nenhum jogo, tenta na próxima subida", e);
        }
    }
}
