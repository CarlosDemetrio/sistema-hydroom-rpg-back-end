package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaHabilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Habilidades que chegam com o nível da classe. Só entra na progressão a que tem nível mínimo; a sem
 * classe serve a todas. Não usa o FichaService, que chama este: daria círculo.
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class HabilidadeProgressaoService {

    static final int MAXIMO_POR_FICHA = 50;
    private static final int NIVEL_INICIAL = 1;

    private final HabilidadeConfigRepository configRepository;
    private final FichaHabilidadeRepository repository;
    private final PartesDoJogoService partesDoJogoService;

    /** As que o personagem já alcançou e não tem, a mais alta de cada corrente. */
    public List<HabilidadeConfig> disponiveis(Ficha ficha) {
        return disponiveis(ficha, nivel(ficha), repository.findByFichaIdComConfig(ficha.getId()));
    }

    /** As que ainda vêm com o nível, fora o que a ficha já tem e o que veio antes disso. */
    public List<HabilidadeConfig> proximas(Ficha ficha) {
        int nivel = nivel(ficha);
        Set<Long> jaPassou = jaPassou(repository.findByFichaIdComConfig(ficha.getId()));
        return daProgressao(ficha)
                .filter(h -> h.getNivelMinimo() > nivel && !jaPassou.contains(h.getId()))
                .sorted(Comparator.comparing(HabilidadeConfig::getNivelMinimo)
                        .thenComparing(HabilidadeConfig::getOrdemExibicao))
                .toList();
    }

    /**
     * Com a regra SOZINHA, põe as que chegaram em {@code (de, ate]}. Com JOGADOR_ADICIONA só as iniciais, de
     * nível 1, e só quando parte do nível 0. Nunca derruba a subida de nível.
     */
    @Transactional
    public void aoAlcancar(Ficha ficha, int de, int ate) {
        Long jogoId = ficha.getJogo().getId();
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        if (!entraSozinha(partes) || ate <= de) {
            return;
        }
        if (partes.entregaHabilidade() == EntregaHabilidade.JOGADOR_ADICIONA) {
            if (de > 0) {
                return;
            }
            ate = NIVEL_INICIAL;
        }
        List<FichaHabilidade> atuais = repository.findByFichaIdComConfig(ficha.getId());
        for (HabilidadeConfig config : disponiveis(ficha, ate, atuais)) {
            if (config.getNivelMinimo() <= de) {
                continue;
            }
            List<FichaHabilidade> trocadas = anterioresNaFicha(atuais, config);
            if (trocadas.isEmpty() && atuais.size() >= MAXIMO_POR_FICHA) {
                log.info("Ficha {}: habilidade '{}' não entrou, a ficha está cheia", ficha.getId(), config.getNome());
                continue;
            }
            if (atuais.stream().anyMatch(h -> !trocadas.contains(h)
                    && h.nomeVigente().equalsIgnoreCase(config.getNome()))) {
                log.info("Ficha {}: habilidade '{}' não entrou, já há uma com o nome", ficha.getId(), config.getNome());
                continue;
            }
            FichaHabilidade posta = por(ficha, config, atuais);
            atuais.removeAll(trocadas);
            atuais.add(posta);
        }
    }

    /**
     * Na troca de classe do rascunho: saem as iniciais da classe anterior em que ninguém mexeu. A que serve
     * à classe nova fica.
     */
    @Transactional
    public void tirarIniciaisDeOutraClasse(Ficha ficha, Long classeAnterior) {
        if (classeAnterior == null || !entraSozinha(partesDoJogoService.doJogo(ficha.getJogo().getId()))) {
            return;
        }
        repository.findByFichaIdComConfig(ficha.getId()).stream()
                .filter(h -> !h.daPropriaFicha() && h.getAnteriores().isEmpty())
                .filter(h -> {
                    HabilidadeConfig config = h.getHabilidadeConfig();
                    return Objects.equals(config.getNivelMinimo(), NIVEL_INICIAL)
                            && config.getClasseIds().contains(classeAnterior) && !config.serveA(ficha.getClasse());
                })
                .forEach(h -> {
                    h.delete();
                    repository.save(h);
                });
    }

    private static boolean entraSozinha(PartesDoJogo partes) {
        return partes.entregaHabilidade() != EntregaHabilidade.MESTRE_ENTREGA
                && partes.ligada(ParteDoJogo.HABILIDADES);
    }

    /**
     * Põe a habilidade. Se a ficha tem uma anterior dela, a linha mais próxima na corrente passa a ser
     * esta, guardando os nomes; as outras anteriores saem.
     */
    @Transactional
    public FichaHabilidade por(Ficha ficha, HabilidadeConfig config, List<FichaHabilidade> atuais) {
        List<FichaHabilidade> trocadas = anterioresNaFicha(atuais, config);
        if (trocadas.isEmpty()) {
            return repository.save(FichaHabilidade.builder().ficha(ficha).habilidadeConfig(config).build());
        }
        // Do mais antigo ao mais novo: a última é a que fica
        Set<String> nomes = new LinkedHashSet<>();
        trocadas.forEach(h -> {
            nomes.addAll(h.getAnteriores());
            nomes.add(h.nomeVigente());
        });
        FichaHabilidade linha = trocadas.getLast();
        trocadas.stream().filter(h -> h != linha).forEach(h -> {
            h.delete();
            repository.save(h);
        });
        linha.setHabilidadeConfig(config);
        linha.setAnteriores(new ArrayList<>(nomes));
        return repository.save(linha);
    }

    /** As linhas da ficha que vêm antes de {@code config} na corrente, da mais antiga à mais nova. */
    static List<FichaHabilidade> anterioresNaFicha(List<FichaHabilidade> atuais, HabilidadeConfig config) {
        List<FichaHabilidade> achadas = new ArrayList<>();
        for (HabilidadeConfig anterior : corrente(config.getEvoluiDe())) {
            atuais.stream()
                    .filter(h -> !h.daPropriaFicha() && h.getHabilidadeConfig().getId().equals(anterior.getId()))
                    .forEach(achadas::add);
        }
        return achadas.reversed();
    }

    /** {@code config} e tudo de que ela evoluiu, da mais nova à mais antiga. */
    static List<HabilidadeConfig> corrente(HabilidadeConfig config) {
        List<HabilidadeConfig> corrente = new ArrayList<>();
        Set<Long> vistas = new HashSet<>();
        for (HabilidadeConfig h = config; h != null && vistas.add(h.getId()); h = h.getEvoluiDe()) {
            corrente.add(h);
        }
        return corrente;
    }

    private List<HabilidadeConfig> disponiveis(Ficha ficha, int nivel, List<FichaHabilidade> atuais) {
        Set<Long> jaPassou = jaPassou(atuais);
        List<HabilidadeConfig> alcancadas = daProgressao(ficha)
                .filter(h -> h.getNivelMinimo() <= nivel && !jaPassou.contains(h.getId()))
                .toList();
        Set<Long> superadas = new HashSet<>();
        alcancadas.forEach(h -> corrente(h.getEvoluiDe()).forEach(c -> superadas.add(c.getId())));
        return alcancadas.stream().filter(h -> !superadas.contains(h.getId())).toList();
    }

    /** O que a ficha tem, e tudo o que veio antes disso. */
    private static Set<Long> jaPassou(List<FichaHabilidade> atuais) {
        Set<Long> ids = new HashSet<>();
        atuais.stream().filter(h -> !h.daPropriaFicha())
                .forEach(h -> corrente(h.getHabilidadeConfig()).forEach(c -> ids.add(c.getId())));
        return ids;
    }

    private java.util.stream.Stream<HabilidadeConfig> daProgressao(Ficha ficha) {
        return configRepository.findByJogoIdOrderByOrdemExibicao(ficha.getJogo().getId()).stream()
                .filter(h -> h.getNivelMinimo() != null && h.serveA(ficha.getClasse()));
    }

    private static int nivel(Ficha ficha) {
        return Objects.requireNonNullElse(ficha.getNivel(), 1);
    }
}
