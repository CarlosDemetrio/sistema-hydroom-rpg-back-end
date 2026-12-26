package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesRaciaisProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Entrega a um jogo que já existe o conteúdo pronto que ele ainda não recebeu. Só acrescenta, uma vez
 * por jogo: o que o Mestre apagar depois não volta.
 */
@Service
@RequiredArgsConstructor
public class ConteudoProntoService {

    private final JogoRepository jogoRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final HabilidadeConfigService habilidades;
    private final DefaultClassesRaciaisProvider classesRaciais;
    private final GameConfigInitializerService initializer;
    private final Eventos eventos;

    /** Quantas entraram; zero se o jogo já tinha recebido. A marca e as habilidades valem juntas. */
    @Transactional
    public int entregarHabilidades(Long jogoId) {
        if (jogoRepository.marcarHabilidadesProntas(jogoId) == 0) {
            return 0;
        }
        Jogo jogo = jogoRepository.findById(jogoId).orElseThrow();
        Set<String> raciais = classesRaciais.get().stream().map(c -> chave(c.nome())).collect(Collectors.toSet());
        return habilidades.criarPadrao(jogo, classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                // Nome de classe racial sem raça é classe do Mestre: não ganha habilidade
                .filter(c -> !c.getRacaIds().isEmpty() || !raciais.contains(chave(c.getNome())))
                .map(ClassePersonagem::getId)
                .toList()).size();
    }

    /**
     * Quantas classes de raça entraram, com as habilidades delas. Fica de fora a de nome que o jogo já usa
     * e a de raça que ele não tem.
     */
    @Transactional
    public int entregarClassesRaciais(Long jogoId) {
        if (jogoRepository.marcarClassesRaciaisProntas(jogoId) == 0) {
            return 0;
        }
        Jogo jogo = jogoRepository.findById(jogoId).orElseThrow();
        Map<String, Long> idPorRaca = racaRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(r -> chave(r.getNome()), Raca::getId, (a, b) -> a));
        Set<String> usados = new HashSet<>(classeRepository.nomesUsadosNoJogo(jogoId));
        Map<String, List<Long>> racasDaClasse = new LinkedHashMap<>();
        for (var pronta : classesRaciais.get()) {
            List<Long> racaIds = pronta.racas().stream().map(r -> idPorRaca.get(chave(r))).filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
            if (!racaIds.isEmpty() && !usados.contains(chave(pronta.nome()))) {
                racasDaClasse.put(pronta.nome(), racaIds);
            }
        }
        List<ClasseConfigDTO> entram = classesRaciais.comoClasses().stream()
                .filter(c -> racasDaClasse.containsKey(c.getNome()))
                .toList();
        if (entram.isEmpty()) {
            return 0;
        }
        int ordem = classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .mapToInt(ClassePersonagem::getOrdemExibicao).max().orElse(0);
        for (ClasseConfigDTO classe : entram) {
            classe.setOrdemExibicao(++ordem);
        }
        List<ClassePersonagem> criadas = initializer.criarClassesProntas(jogo, entram, classesRaciais.kits());
        criadas.forEach(c -> c.setRacaIds(racasDaClasse.get(c.getNome())));
        habilidades.criarPadrao(jogo, criadas.stream().map(ClassePersonagem::getId).toList());
        eventos.regras(jogoId);
        return criadas.size();
    }

    private static String chave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }
}
