package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ConteudoProntoService;
import br.com.hydroom.rpg.fichacontrolador.service.KitAntigoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Na subida, entrega aos jogos que faltam as classes e habilidades prontas. Um jogo por transação: a falha
 * de um fica no log, não derruba o servidor nem os outros, e ele é tentado na próxima subida.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConteudoProntoRunner implements ApplicationRunner {

    private final JogoRepository jogoRepository;
    private final ConteudoProntoService conteudo;
    private final KitAntigoService kitAntigo;

    @Override
    public void run(ApplicationArguments args) {
        try {
            for (Long jogoId : jogoRepository.findSemClassesRaciaisProntas()) {
                try {
                    log.info("Jogo {}: {} classe(s) pronta(s) entregue(s)", jogoId,
                            conteudo.entregarClasses(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: classes prontas NÃO entregues, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Classes prontas NÃO entregues a nenhum jogo, tenta na próxima subida", e);
        }
        try {
            for (Long jogoId : jogoRepository.findSemClassesComunsRetiradas()) {
                try {
                    log.info("Jogo {}: {} classe(s) comum(ns) retirada(s)", jogoId,
                            conteudo.retirarClassesComuns(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: classes comuns NÃO retiradas, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Classes comuns NÃO retiradas de nenhum jogo, tenta na próxima subida", e);
        }
        try {
            for (Long jogoId : jogoRepository.findSemItensPorAtributo()) {
                try {
                    log.info("Jogo {}: {} item(ns) passaram a pedir atributo no lugar do nível", jogoId,
                            conteudo.trocarNivelPorAtributo(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: itens NÃO trocados de nível para atributo, tenta na próxima subida",
                            jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Nível de item NÃO trocado por atributo em nenhum jogo, tenta na próxima subida", e);
        }
        try {
            for (Long jogoId : jogoRepository.findSemKitAntigoTrocado()) {
                try {
                    log.info("Jogo {}: kit antigo trocado em {} linha(s) de ficha", jogoId, kitAntigo.trocar(jogoId));
                } catch (Exception e) {
                    log.error("Jogo {}: kit antigo NÃO trocado, tenta na próxima subida", jogoId, e);
                }
            }
        } catch (Exception e) {
            log.error("Kit antigo NÃO trocado em nenhum jogo, tenta na próxima subida", e);
        }
    }
}
