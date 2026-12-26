package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo;
import br.com.hydroom.rpg.fichacontrolador.service.Tags;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service para gerenciamento de configurações de habilidades.
 *
 * <p>Habilidades podem ser criadas, editadas e deletadas por MESTRE e JOGADOR.</p>
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class HabilidadeConfigService
        extends AbstractConfiguracaoService<HabilidadeConfig, HabilidadeConfigRepository> {

    private final ConfiguracaoClasseRepository classeRepository;
    private final AuthorizationService authz;

    private final DefaultHabilidadesProvider prontas;
    private final JogoRepository jogoRepository;

    /** Quantas habilidades prontas há para uma classe do jogo, e quantas ele ainda não tem. */
    public record PadraoDaClasse(Long classeId, String classe, int total, int faltam) {}

    public HabilidadeConfigService(HabilidadeConfigRepository repository,
                                   ConfiguracaoClasseRepository classeRepository, AuthorizationService authz,
                                   DefaultHabilidadesProvider prontas, JogoRepository jogoRepository) {
        super(repository, "HabilidadeConfig");
        this.classeRepository = classeRepository;
        this.authz = authz;
        this.prontas = prontas;
        this.jogoRepository = jogoRepository;
    }

    /** Para a rota: a permissão já foi conferida nela, e o ADMIN não precisa participar do jogo. */
    public List<PadraoDaClasse> padraoPorClasse(Long jogoId) {
        return padraoPorClasse(jogo(jogoId));
    }

    @Transactional
    public List<HabilidadeConfig> criarPadrao(Long jogoId, List<Long> classeIds) {
        return criarPadrao(jogo(jogoId), classeIds);
    }

    private Jogo jogo(Long jogoId) {
        return jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    /**
     * As prontas destas classes (achadas pelo nome) que o jogo não tem pelo nome, sem gravar e na ordem
     * do arquivo. A evolução aponta para a nova, também daqui, ou para a homônima que o jogo já tem.
     */
    public List<HabilidadeConfig> padraoQueFalta(Jogo jogo, List<ClassePersonagem> classes) {
        Map<String, Long> idPorClasse = classes.stream().collect(Collectors.toMap(
                c -> chave(c.getNome()), ClassePersonagem::getId, (a, b) -> a));
        Map<String, HabilidadeConfig> porNome = repository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(h -> chave(h.getNome()), h -> h, (a, b) -> a));
        List<HabilidadeConfig> faltam = new ArrayList<>();
        for (var pronta : prontas.get()) {
            List<Long> classeIds = pronta.classes().stream().map(c -> idPorClasse.get(chave(c)))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
            if (classeIds.isEmpty() || porNome.containsKey(chave(pronta.nome()))) {
                continue;
            }
            HabilidadeConfig nova = HabilidadeConfig.builder()
                    .jogo(jogo)
                    .nome(pronta.nome())
                    .descricao(pronta.descricao())
                    .danoEfeito(pronta.danoEfeito())
                    .custoEssencia(semZero(pronta.custoEssencia()))
                    .tags(Tags.limpar(pronta.tags()))
                    .badalares(nomes(pronta.badalares()))
                    .classeIds(classeIds)
                    .nivelMinimo(pronta.nivelMinimo())
                    .evoluiDe(pronta.evoluiDe() == null ? null : porNome.get(chave(pronta.evoluiDe())))
                    .build();
            porNome.put(chave(nova.getNome()), nova);
            faltam.add(nova);
        }
        return faltam;
    }

    /** O que há para trazer em cada classe do jogo que tem habilidade pronta. */
    public List<PadraoDaClasse> padraoPorClasse(Jogo jogo) {
        return classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .map(classe -> {
                    int total = (int) prontas.get().stream()
                            .filter(p -> p.classes().stream().anyMatch(c -> chave(c).equals(chave(classe.getNome()))))
                            .count();
                    return new PadraoDaClasse(classe.getId(), classe.getNome(), total,
                            padraoQueFalta(jogo, List.of(classe)).size());
                })
                .filter(padrao -> padrao.total() > 0)
                .toList();
    }

    /** Para jogo criado antes delas, classe nova ou habilidade excluída. */
    @Transactional
    public List<HabilidadeConfig> criarPadrao(Jogo jogo, List<Long> classeIds) {
        List<ClassePersonagem> doJogo = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        List<ClassePersonagem> escolhidas = classeIds.stream().distinct()
                .map(id -> doJogo.stream().filter(c -> c.getId().equals(id)).findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException("ClassePersonagem", id)))
                .toList();
        int ordem = calcularProximaOrdemExibicao(jogo.getId(), "HabilidadeConfig");
        // criar() pode devolver um registro excluído que voltou: a evolução aponta para o devolvido
        Map<HabilidadeConfig, HabilidadeConfig> gravadas = new IdentityHashMap<>();
        List<HabilidadeConfig> criadas = new ArrayList<>();
        for (HabilidadeConfig nova : padraoQueFalta(jogo, escolhidas)) {
            nova.setOrdemExibicao(ordem++);
            nova.setEvoluiDe(gravadas.getOrDefault(nova.getEvoluiDe(), nova.getEvoluiDe()));
            HabilidadeConfig gravada = criar(nova);
            gravadas.put(nova, gravada);
            criadas.add(gravada);
        }
        return criadas;
    }

    private static String chave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }

    /**
     * Põe classe, nível e evolução, que o mapper deixa de fora. Nulo mantém o que está; lista vazia e
     * zero limpam. Só o Mestre muda.
     */
    public void ligar(HabilidadeConfig habilidade, Long jogoId, List<Long> classeIds, Integer nivelMinimo,
                      Long evoluiDeId) {
        List<Long> classes = classeIds == null ? habilidade.getClasseIds()
                : classeIds.stream().filter(Objects::nonNull).distinct()
                        .collect(Collectors.toCollection(ArrayList::new));
        Integer nivel = nivelMinimo == null ? habilidade.getNivelMinimo() : semZero(nivelMinimo);
        Long anteriorAtual = habilidade.getEvoluiDe() == null ? null : habilidade.getEvoluiDe().getId();
        Long anterior = evoluiDeId == null ? anteriorAtual : evoluiDeId == 0 ? null : evoluiDeId;

        boolean mudaAnterior = !Objects.equals(anterior, anteriorAtual);
        if (!mudaAnterior && Objects.equals(nivel, habilidade.getNivelMinimo())
                && Set.copyOf(classes).equals(Set.copyOf(habilidade.getClasseIds()))) {
            return;
        }
        if (!authz.isMestreNoJogo(jogoId)) {
            throw new ForbiddenException(ValidationMessages.Habilidade.SO_O_MESTRE_DEFINE);
        }
        classes.stream()
                .filter(id -> !habilidade.getClasseIds().contains(id))
                .forEach(id -> classeRepository.findById(id).filter(MesmoJogo.doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("ClassePersonagem", id)));
        if (mudaAnterior) {
            habilidade.setEvoluiDe(anterior == null ? null : semVolta(habilidade, buscarDoJogo(anterior, jogoId)));
        }
        habilidade.setClasseIds(classes);
        habilidade.setNivelMinimo(nivel);
    }

    private static HabilidadeConfig semVolta(HabilidadeConfig habilidade, HabilidadeConfig anterior) {
        Set<Long> vistas = new HashSet<>();
        for (HabilidadeConfig a = anterior; a != null && vistas.add(a.getId()); a = a.getEvoluiDe()) {
            if (a.getId().equals(habilidade.getId())) {
                throw new BusinessException(ValidationMessages.Habilidade.EVOLUCAO_EM_CIRCULO);
            }
        }
        return anterior;
    }

    @Override
    public List<HabilidadeConfig> listar(Long jogoId) {
        log.debug("Listando habilidades para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria um HabilidadeConfig, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public HabilidadeConfig criar(HabilidadeConfig configuracao) {
        configuracao.setCustoEssencia(semZero(configuracao.getCustoEssencia()));
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "HabilidadeConfig"));
        }
        configuracao.setTags(Tags.limpar(configuracao.getTags()));
        configuracao.setBadalares(nomes(configuracao.getBadalares()));
        return super.criar(configuracao);
    }

    @Override
    protected void validarAntesCriar(HabilidadeConfig configuracao) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(
                configuracao.getJogo().getId(), configuracao.getNome())) {
            throw new ConflictException(
                "Já existe uma habilidade com o nome '" + configuracao.getNome() + "' neste jogo");
        }
    }

    @Override
    protected void validarAntesAtualizar(HabilidadeConfig existente, HabilidadeConfig atualizado) {
        if (atualizado.getNome() != null && !existente.getNome().equalsIgnoreCase(atualizado.getNome())) {
            if (repository.existsByJogoIdAndNomeIgnoreCase(
                    existente.getJogo().getId(), atualizado.getNome())) {
                throw new ConflictException(
                    "Já existe uma habilidade com o nome '" + atualizado.getNome() + "' neste jogo");
            }
        }
    }

    @Override
    protected void atualizarCampos(HabilidadeConfig existente, HabilidadeConfig atualizado) {
        if (atualizado.getNome() != null) {
            existente.setNome(atualizado.getNome());
        }
        existente.setDescricao(atualizado.getDescricao());
        existente.setTags(Tags.limpar(atualizado.getTags()));
        existente.setBadalares(nomes(atualizado.getBadalares()));
        existente.setDanoEfeito(atualizado.getDanoEfeito());
        existente.setCustoEssencia(semZero(atualizado.getCustoEssencia()));
        copiarProgressao(atualizado, existente);
        if (atualizado.getOrdemExibicao() != null) {
            existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        }
    }

    /** O restaurado preserva as coleções: sem isto as tags antigas voltariam. */
    @Override
    protected void copiarSubRegistros(HabilidadeConfig restaurado, HabilidadeConfig nova) {
        restaurado.setTags(nova.getTags());
        restaurado.setBadalares(nova.getBadalares());
        copiarProgressao(nova, restaurado);
    }

    private static void copiarProgressao(HabilidadeConfig de, HabilidadeConfig para) {
        para.setClasseIds(new ArrayList<>(de.getClasseIds()));
        para.setNivelMinimo(de.getNivelMinimo());
        para.setEvoluiDe(de.getEvoluiDe());
    }

    /** Um nome por linha na coluna: sem quebra dentro do nome e sem repetido. */
    public static List<String> nomes(List<String> nomes) {
        return nomes == null ? new ArrayList<>() : nomes.stream()
                .filter(n -> n != null && !n.isBlank())
                .map(n -> n.replaceAll("\\s+", " ").strip())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** Custo zero é o mesmo que não gastar. */
    public static Integer semZero(Integer custo) {
        return custo != null && custo == 0 ? null : custo;
    }
}
