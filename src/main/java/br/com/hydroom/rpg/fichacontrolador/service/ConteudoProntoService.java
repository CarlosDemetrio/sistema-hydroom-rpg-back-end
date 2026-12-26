package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entrega a um jogo que já existe o conteúdo pronto que ele ainda não recebeu. Só acrescenta, uma vez
 * por jogo: o que o Mestre apagar depois não volta.
 */
@Service
@RequiredArgsConstructor
public class ConteudoProntoService {

    private final JogoRepository jogoRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final HabilidadeConfigService habilidades;

    /** Quantas entraram; zero se o jogo já tinha recebido. A marca e as habilidades valem juntas. */
    @Transactional
    public int entregarHabilidades(Long jogoId) {
        if (jogoRepository.marcarHabilidadesProntas(jogoId) == 0) {
            return 0;
        }
        Jogo jogo = jogoRepository.findById(jogoId).orElseThrow();
        return habilidades.criarPadrao(jogo, classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(ClassePersonagem::getId)
                .toList()).size();
    }
}
