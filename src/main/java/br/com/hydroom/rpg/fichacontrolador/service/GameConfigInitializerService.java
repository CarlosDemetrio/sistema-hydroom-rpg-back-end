package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.EscadaPadrao;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.CatalogoPadraoDeItens;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.NpcDificuldadeConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.FaixaCarga;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.config.GameDefaultConfigProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultKitsProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.*;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BadalarConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.Set;

/**
 * Service responsável por inicializar configurações padrão de um jogo.
 *
 * <p>Responsabilidades:</p>
 * <ul>
 *   <li>Criar todas as configurações default ao criar um jogo</li>
 *   <li>Verificar se configs já existem (evitar duplicação)</li>
 *   <li>Relacionar configs entre si (ex: bônus raciais com atributos)</li>
 * </ul>
 *
 * <p><strong>Chamado por</strong>: {@code JogoService.criarJogo()}</p>
 *
 * @author Carlos Demétrio
 * @since 2026-02-05
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GameConfigInitializerService {

    // Repositories
    private final RegrasJogoRepository regrasJogoRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final CondicaoConfiguracaoService condicaoService;
    private final JogoRepository jogoRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final TipoAptidaoRepository tipoAptidaoRepository;
    private final ConfiguracaoNivelRepository nivelRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ClassePontosConfigRepository classePontosConfigRepository;
    private final ClasseBonusRepository classeBonusRepository;
    private final ClasseAptidaoBonusRepository classeAptidaoBonusRepository;
    private final ClasseVantagemPreDefinidaRepository classeVantagemPreDefinidaRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final RacaPontosConfigRepository racaPontosConfigRepository;
    private final RacaBonusAtributoRepository racaBonusAtributoRepository;
    private final RacaClassePermitidaRepository racaClassePermitidaRepository;
    private final RacaVantagemPreDefinidaRepository racaVantagemPreDefinidaRepository;
    private final DadoProspeccaoConfigRepository prospeccaoRepository;
    private final GeneroConfigRepository generoRepository;
    private final IndoleConfigRepository indoleRepository;
    private final PresencaConfigRepository presencaRepository;
    private final BadalarConfigService badalarService;
    private final BadalarConfigRepository badalarRepository;
    private final MembroCorpoConfigRepository membroCorpoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final VantagemEfeitoRepository vantagemEfeitoRepository;
    private final VantagemPreRequisitoRepository vantagemPreRequisitoRepository;
    private final BonusConfigRepository bonusConfigRepository;
    private final PontosVantagemConfigRepository pontosVantagemRepository;
    private final CategoriaVantagemRepository categoriaVantagemRepository;
    private final RaridadeItemConfigRepository raridadeItemConfigRepository;
    private final TipoItemConfigRepository tipoItemConfigRepository;
    private final ItemConfigRepository itemConfigRepository;
    private final KitConfigRepository kitRepository;
    private final ClasseEquipamentoInicialRepository classeEquipamentoRepository;
    private final DefaultClassesProntasProvider classesProntas;
    private final MoedaConfigRepository moedaRepository;
    private final NpcDificuldadeConfigRepository npcDificuldadeRepository;

    // Provider de dados default
    private final GameDefaultConfigProvider defaultProvider;
    private final MontagemDeItem montagemDeItem;
    private final HabilidadeConfigService habilidadeService;
    private final HabilidadeConfigRepository habilidadeRepository;

    /**
     * Inicializa todas as configurações padrão para um jogo.
     *
     * <p><strong>Ordem de inicialização:</strong></p>
     * <ol>
     *   <li>AtributoConfig</li>
     *   <li>TipoAptidao</li>
     *   <li>AptidaoConfig</li>
     *   <li>BonusConfig (antes de ClasseBonus)</li>
     *   <li>NivelConfig</li>
     *   <li>PontosVantagemConfig</li>
     *   <li>CategoriaVantagem (antes de VantagemConfig)</li>
     *   <li>ClassePersonagem</li>
     *   <li>RacaConfig</li>
     *   <li>RacaBonusAtributo</li>
     *   <li>DadoProspeccaoConfig</li>
     *   <li>GeneroConfig</li>
     *   <li>IndoleConfig</li>
     *   <li>PresencaConfig</li>
     *   <li>MembroCorpoConfig</li>
     *   <li>VantagemConfig</li>
     *   <li>RaridadeItemConfig</li>
     *   <li>TipoItemConfig</li>
     *   <li>ItemConfig (com efeitos cascaded)</li>
     * </ol>
     *
     * @param jogoId ID do jogo a ser inicializado
     * @throws ResourceNotFoundException se jogo não existe
     * @throws IllegalStateException se configs já foram inicializadas
     */
    @Transactional
    public void initializeGameConfigs(Long jogoId) {
        log.info("Inicializando configurações padrão para jogo ID: {}", jogoId);

        // 1. Buscar jogo
        Jogo jogo = jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        // 2. Verificar se já tem configs (evitar duplicação)
        if (hasExistingConfigs(jogoId)) {
            log.warn("Jogo {} já possui configurações. Pulando inicialização.", jogoId);
            return;
        }

        log.info("Criando configurações padrão para jogo '{}'...", jogo.getNome());

        // 3. Criar atributos
        log.debug("Criando atributos...");
        List<AtributoConfig> atributos = createAtributos(jogo, defaultProvider.getDefaultAtributos());
        criarRegras(jogo, atributos);
        createNpcDificuldades(jogo, atributos, defaultProvider.getDefaultNpcDificuldades());
        MoedaConfig moedaDosPrecos = moedaRepository.saveAll(MoedaConfigService.padraoDeJogoNovo(jogo)).stream()
                .filter(MoedaConfig::isPrecoCatalogo).findFirst().orElseThrow();

        // 4. Criar tipos de aptidão (FISICA e MENTAL)
        log.debug("Criando tipos de aptidão...");
        Map<String, TipoAptidao> tiposAptidao = createTiposAptidao(jogo);

        // 5. Criar aptidões
        log.debug("Criando aptidões...");
        Map<String, AptidaoConfig> aptidoes =
                createAptidoes(jogo, tiposAptidao, defaultProvider.getDefaultAptidoes());

        // 6. Criar bônus calculados (antes de ClasseBonus para que ClasseBonus possa referenciar)
        log.debug("Criando bônus calculados...");
        Map<String, BonusConfig> bonusMap = createBonus(jogo, defaultProvider.getDefaultBonus());

        // 6.1 Criar condições (depois de atributos e bônus, que os efeitos apontam)
        createCondicoes(jogo);

        // 7. Criar níveis
        log.debug("Criando níveis...");
        createNiveis(jogo, defaultProvider.getDefaultNiveis());

        // 8. Criar pontos de vantagem por nível
        log.debug("Criando pontos de vantagem por nível...");
        createPontosVantagem(jogo, defaultProvider.getDefaultPontosVantagem());

        // 9. Criar categorias de vantagem (antes de VantagemConfig)
        log.debug("Criando categorias de vantagem...");
        Map<String, CategoriaVantagem> categorias = createCategoriasVantagem(jogo, defaultProvider.getDefaultCategoriasVantagem());

        // 10. Criar classes
        log.debug("Criando classes...");
        List<ClasseConfigDTO> classesDefault = classesProntas.comoClasses();
        List<ClassePersonagem> classes = createClasses(jogo, classesDefault);

        // 11. Criar raças
        log.debug("Criando raças...");
        List<RacaConfigDTO> racasDefault = defaultProvider.getDefaultRacas();
        List<Raca> racas = createRacas(jogo, racasDefault);
        ligarRacasDasClasses(classes, racas);

        // 12. Criar bônus raciais
        log.debug("Criando bônus raciais...");
        createBonusRaciais(racas, atributos, defaultProvider.getDefaultBonusRaciais());

        // 13. Criar prospecções
        log.debug("Criando dados de prospecção...");
        createProspeccoes(jogo, defaultProvider.getDefaultProspeccoes());

        // 14. Criar gêneros
        log.debug("Criando gêneros...");
        createGeneros(jogo, defaultProvider.getDefaultGeneros());

        // 15. Criar índoles
        log.debug("Criando índoles...");
        createIndoles(jogo, defaultProvider.getDefaultIndoles());

        // 16. Criar presenças
        log.debug("Criando presenças...");
        createPresencas(jogo, defaultProvider.getDefaultPresencas());

        // 17. Criar membros do corpo
        log.debug("Criando membros do corpo...");
        createMembrosCorpo(jogo, defaultProvider.getDefaultMembrosCorpo());

        // 18. Criar vantagens (após CategoriaVantagem)
        log.debug("Criando vantagens...");
        createVantagens(jogo, categorias, defaultProvider.getDefaultVantagens());

        // 18.1 Criar vantagens predefinidas de classes e raças (dependem de VantagemConfig)
        log.debug("Criando vantagens predefinidas de classes...");
        createClasseVantagensPreDefinidas(classes, classesDefault, jogo.getId());

        log.debug("Criando vantagens predefinidas de raças...");
        createRacaVantagensPreDefinidas(racas, racasDefault, jogo.getId());

        // 19. Criar raridades de itens
        log.debug("Criando raridades de itens...");
        Map<String, RaridadeItemConfig> raridadeMap = createRaridades(jogo, defaultProvider.getDefaultRaridades());

        // 20. Criar tipos de itens
        log.debug("Criando tipos de itens...");
        Map<String, TipoItemConfig> tipoMap = createTipos(jogo, defaultProvider.getDefaultTipos());

        // 21. Criar itens (com efeitos cascaded) — referencia bônus e atributos já criados
        log.debug("Criando itens...");
        Map<String, AtributoConfig> atributoMap = atributos.stream()
                .collect(Collectors.toMap(AtributoConfig::getAbreviacao, a -> a));
        Map<String, ItemConfig> itens = createItens(
                jogo, raridadeMap, tipoMap, bonusMap, atributoMap, aptidoes,
                defaultProvider.getDefaultItens(), moedaDosPrecos);

        // 22. Kits iniciais das classes (dependem de classes e itens)
        createKits(classes, itens, classesProntas.kits());
        createKitsDeAventureiro(jogo, itens);

        // 23. Badalares (a parte nasce desligada)
        badalarRepository.saveAll(badalarService.padraoQueFalta(jogo));

        // 24. Habilidades prontas das classes (a anterior de cada evolução vem antes dela)
        List<HabilidadeConfig> habilidades = habilidadeService.padraoQueFalta(jogo, classes);
        for (int i = 0; i < habilidades.size(); i++) {
            habilidades.get(i).setOrdemExibicao(i + 1);
        }
        habilidadeRepository.saveAll(habilidades);
        jogoRepository.marcarHabilidadesProntas(jogoId);
        jogoRepository.marcarClassesRaciaisProntas(jogoId);
        jogoRepository.marcarClassesComunsRetiradas(jogoId);
        jogoRepository.marcarItensPorAtributo(jogoId);
        jogoRepository.marcarKitAntigoTrocado(jogoId);

        log.info("Configuracoes padrao criadas com sucesso para jogo '{}'", jogo.getNome());
    }

    /**
     * Grava classes prontas num jogo que já existe, com pontos, bônus, aptidões, vantagens e kit. A linha
     * que aponta para algo que o jogo não tem pelo nome é pulada.
     */
    @Transactional
    public List<ClassePersonagem> criarClassesProntas(Jogo jogo, List<ClasseConfigDTO> prontas,
                                                      List<DefaultKitsProvider.ItemDeKit> kits) {
        List<ClassePersonagem> classes = createClasses(jogo, prontas);
        createVantagensEKits(jogo, classes, prontas, kits);
        return classes;
    }

    /**
     * Põe em classes que já existem o que vier em cada uma: a parte com lista vazia não é tocada. Os nomes
     * são os do jogo, e as linhas antigas da parte já saíram do banco.
     */
    @Transactional
    public void completarClasses(Jogo jogo, List<ClassePersonagem> classes, List<ClasseConfigDTO> partes,
                                 List<DefaultKitsProvider.ItemDeKit> kits) {
        createPontosEBonus(jogo, classes, partes);
        createVantagensEKits(jogo, classes, partes, kits);
    }

    private void createVantagensEKits(Jogo jogo, List<ClassePersonagem> classes, List<ClasseConfigDTO> dtos,
                                      List<DefaultKitsProvider.ItemDeKit> kits) {
        createClasseVantagensPreDefinidas(classes, dtos, jogo.getId());
        Map<String, ItemConfig> itens = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(ItemConfig::getNome, i -> i, (a, b) -> a));
        Set<String> nomes = classes.stream().map(ClassePersonagem::getNome).collect(Collectors.toSet());
        createKits(classes, itens, kits.stream().filter(k -> nomes.contains(k.classe())).toList());
    }

    /**
     * Verifica se o jogo já possui configurações.
     * Checa apenas atributos - se tiver pelo menos 1, considera que já foi inicializado.
     *
     * @param jogoId ID do jogo
     * @return true se já possui configs, false caso contrário
     */
    private boolean hasExistingConfigs(Long jogoId) {
        long count = atributoRepository.countByJogoId(jogoId);
        return count > 0;
    }

    /**
     * Cria atributos padrão para o jogo.
     */
    /** Sigla que o jogo não tem é pulada. */
    private void createNpcDificuldades(Jogo jogo, List<AtributoConfig> atributos, List<NpcDificuldadeConfigDTO> dtos) {
        Map<String, AtributoConfig> porSigla = atributos.stream()
                .collect(Collectors.toMap(AtributoConfig::getAbreviacao, a -> a));
        npcDificuldadeRepository.saveAll(dtos.stream().map(dto -> {
            NpcDificuldadeConfig modelo = NpcDificuldadeConfig.builder()
                    .jogo(jogo)
                    .nome(dto.nome())
                    .foco(dto.foco())
                    .ordemExibicao(dto.ordemExibicao())
                    .percentual(dto.percentual())
                    .build();
            dto.valores().forEach((sigla, valor) -> {
                AtributoConfig atributo = porSigla.get(sigla);
                if (atributo != null) {
                    modelo.getValoresAtributo().add(NpcDificuldadeAtributo.builder()
                            .npcDificuldadeConfig(modelo)
                            .atributoConfig(atributo)
                            .valorBase(valor)
                            .build());
                }
            });
            return modelo;
        }).toList());
    }

    /** Padrão do dono: Agilidade −2 acima do limite e −5 acima de uma vez e meia. */
    private void createCondicoes(Jogo jogo) {
        List<CondicaoConfig> condicoes = condicaoService.padraoQueFalta(jogo);
        int ordem = 0;
        for (CondicaoConfig condicao : condicoes) {
            condicao.setOrdemExibicao(++ordem);
        }
        condicaoRepository.saveAll(condicoes);
    }

    private void criarRegras(Jogo jogo, List<AtributoConfig> atributos) {
        RegrasJogo regras = RegrasJogo.builder()
                .jogo(jogo)
                .influenciaLigada(true)
                .jogadorRedistribuiPontos(false)
                .jogadorVeItensDoMestre(false)
                .renascerXpAMais(EscadaPadrao.RENASCER_XP_A_MAIS_JOGO_NOVO)
                .build();
        atributos.stream()
                .filter(a -> "AGI".equalsIgnoreCase(a.getAbreviacao()))
                .findFirst()
                .ifPresent(agilidade -> regras.setFaixasCarga(new ArrayList<>(List.of(
                        faixa(100, agilidade.getId(), 2), faixa(150, agilidade.getId(), 5)))));
        regrasJogoRepository.save(regras);
    }

    private static FaixaCarga faixa(int aPartirDe, Long atributoId, int valor) {
        return new FaixaCarga(aPartirDe,
                List.of(new FaixaCarga.Penalidade(AlvoEfeito.ATRIBUTO, atributoId, valor)));
    }

    private List<AtributoConfig> createAtributos(Jogo jogo, List<AtributoConfigDTO> dtos) {
        List<AtributoConfig> entities = dtos.stream()
                .map(dto -> AtributoConfig.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .abreviacao(dto.getAbreviacao())
                        .descricao(dto.getDescricao())
                        .formulaImpeto(dto.getFormulaImpeto())
                        .descricaoImpeto(dto.getUnidadeImpeto())
                        .valorMinimo(dto.getValorMinimo() != null ? dto.getValorMinimo() : 0)
                        .valorMaximo(dto.getValorMaximo() != null ? dto.getValorMaximo() : 999)
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        List<AtributoConfig> saved = atributoRepository.saveAll(entities);
        log.debug("{} atributos criados", saved.size());
        return saved;
    }

    /**
     * Cria tipos de aptidão (FISICA e MENTAL).
     * Deve ser chamado ANTES de criar aptidões.
     */
    private Map<String, TipoAptidao> createTiposAptidao(Jogo jogo) {
        TipoAptidao fisica = TipoAptidao.builder()
                .jogo(jogo)
                .nome("Física")
                .descricao("Aptidões físicas e corporais")
                .ordemExibicao(1)
                .build();

        TipoAptidao mental = TipoAptidao.builder()
                .jogo(jogo)
                .nome("Mental")
                .descricao("Aptidões mentais e sociais")
                .ordemExibicao(2)
                .build();

        List<TipoAptidao> saved = tipoAptidaoRepository.saveAll(List.of(fisica, mental));
        log.debug("{} tipos de aptidão criados", saved.size());

        Map<String, TipoAptidao> map = new HashMap<>();
        map.put("FISICA", saved.get(0));
        map.put("MENTAL", saved.get(1));
        return map;
    }

    /**
     * Cria aptidões padrão para o jogo.
     */
    private Map<String, AptidaoConfig> createAptidoes(Jogo jogo, Map<String, TipoAptidao> tiposAptidao, List<AptidaoConfigDTO> dtos) {
        List<AptidaoConfig> entities = dtos.stream()
                .map(dto -> {
                    TipoAptidao tipo = tiposAptidao.get(dto.getTipo());
                    return AptidaoConfig.builder()
                            .jogo(jogo)
                            .tipoAptidao(tipo)
                            .nome(dto.getNome())
                            .descricao(dto.getDescricao())
                            .ordemExibicao(dto.getOrdemExibicao())
                            .build();
                })
                .toList();

        List<AptidaoConfig> saved = aptidaoRepository.saveAll(entities);
        log.debug("{} aptidões criadas", saved.size());
        return saved.stream().collect(Collectors.toMap(AptidaoConfig::getNome, a -> a));
    }

    /**
     * Cria bônus calculados padrão para o jogo (B.B.A, B.B.M, Defesa, etc.).
     * Deve ser chamado ANTES de criar classes (para ClasseBonus poder referenciar BonusConfig).
     *
     * @return Mapa nome → BonusConfig salvo (usado por createItens para resolver efeitos)
     */
    private Map<String, BonusConfig> createBonus(Jogo jogo, List<BonusConfigDTO> dtos) {
        List<BonusConfig> entities = dtos.stream()
                .map(dto -> BonusConfig.builder()
                        .jogo(jogo)
                        .nome(dto.nome())
                        .sigla(dto.sigla())
                        .formulaBase(dto.formulaBase())
                        .descricao(dto.descricao())
                        .ordemExibicao(dto.ordemExibicao())
                        .build())
                .toList();

        List<BonusConfig> saved = bonusConfigRepository.saveAll(entities);
        log.debug("{} bônus criados", saved.size());
        return saved.stream().collect(Collectors.toMap(BonusConfig::getNome, b -> b));
    }

    /**
     * Cria níveis padrão para o jogo (0-35).
     * BUG-DC-02 corrigido: limitadorAtributo lido do DTO em vez de hardcoded 50.
     */
    private List<NivelConfig> createNiveis(Jogo jogo, List<NivelConfigDTO> dtos) {
        List<NivelConfig> entities = dtos.stream()
                .map(dto -> {
                    NivelConfig nivel = new NivelConfig();
                    nivel.setJogo(jogo);
                    nivel.setNivel(dto.getNivel());
                    nivel.setXpNecessaria(dto.getExperienciaNecessaria());
                    nivel.setPontosAtributo(dto.getPontosAtributo());
                    nivel.setPontosAptidao(dto.getPontosAptidao());
                    nivel.setLimitadorAtributo(dto.getLimitadorAtributo() != null ? dto.getLimitadorAtributo() : 50);
                    nivel.setPermitirRenascimento(dto.getNivel() >= 31);
                    return nivel;
                })
                .toList();

        List<NivelConfig> saved = nivelRepository.saveAll(entities);
        log.debug("{} níveis criados", saved.size());
        return saved;
    }

    /**
     * Cria pontos de vantagem por nível padrão para o jogo.
     */
    private void createPontosVantagem(Jogo jogo, List<PontosVantagemConfigDTO> dtos) {
        List<PontosVantagemConfig> entities = dtos.stream()
                .map(dto -> PontosVantagemConfig.builder()
                        .jogo(jogo)
                        .nivel(dto.nivel())
                        .pontosGanhos(dto.pontos())
                        .build())
                .toList();

        pontosVantagemRepository.saveAll(entities);
        log.debug("{} pontos de vantagem criados", entities.size());
    }

    /**
     * Cria categorias de vantagem padrão para o jogo.
     * Deve ser chamado ANTES de criar vantagens.
     *
     * @return Mapa de nome da categoria → entidade salva (para uso no createVantagens)
     */
    private Map<String, CategoriaVantagem> createCategoriasVantagem(Jogo jogo, List<CategoriaVantagemDTO> dtos) {
        List<CategoriaVantagem> entities = dtos.stream()
                .map(dto -> CategoriaVantagem.builder()
                        .jogo(jogo)
                        .nome(dto.nome())
                        .cor(dto.cor())
                        .ordemExibicao(dto.ordemExibicao())
                        .build())
                .toList();

        List<CategoriaVantagem> saved = categoriaVantagemRepository.saveAll(entities);
        log.debug("{} categorias de vantagem criadas", saved.size());

        Map<String, CategoriaVantagem> map = new HashMap<>();
        for (CategoriaVantagem categoria : saved) {
            map.put(categoria.getNome(), categoria);
        }
        return map;
    }

    /**
     * Cria classes padrão para o jogo e seus pontos de bônus por nível.
     */
    private List<ClassePersonagem> createClasses(Jogo jogo, List<ClasseConfigDTO> dtos) {
        List<ClassePersonagem> entities = dtos.stream()
                .map(dto -> ClassePersonagem.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .descricao(dto.getDescricao())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        List<ClassePersonagem> saved = classeRepository.saveAll(entities);
        createPontosEBonus(jogo, saved, dtos);

        log.debug("{} classes criadas", saved.size());
        return saved;
    }

    private void createPontosEBonus(Jogo jogo, List<ClassePersonagem> classes, List<ClasseConfigDTO> dtos) {
        Map<String, ClassePersonagem> classeMap = classes.stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, c -> c));
        List<ClassePontosConfig> pontos = new ArrayList<>();
        for (ClasseConfigDTO dto : dtos) {
            ClassePersonagem classe = classeMap.get(dto.getNome());
            if (classe != null && dto.getPontosConfig() != null) {
                for (var p : dto.getPontosConfig()) {
                    pontos.add(ClassePontosConfig.builder()
                            .classePersonagem(classe)
                            .nivel(p.nivel())
                            .pontosAtributo(p.pontosAtributo())
                            .pontosVantagem(p.pontosVantagem())
                            .build());
                }
            }
        }
        if (!pontos.isEmpty()) {
            classePontosConfigRepository.saveAll(pontos);
            log.debug("{} ClassePontosConfig entries criadas", pontos.size());
        }

        Map<String, BonusConfig> bonusMap = bonusConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(BonusConfig::getNome, bonus -> bonus));
        List<ClasseBonus> bonusClasses = new ArrayList<>();
        for (ClasseConfigDTO dto : dtos) {
            ClassePersonagem classe = classeMap.get(dto.getNome());
            if (classe == null || dto.getBonusDefaults() == null) {
                continue;
            }

            for (ClasseBonusDefault bonusDefault : dto.getBonusDefaults()) {
                BonusConfig bonus = bonusMap.get(bonusDefault.bonusNome());
                if (bonus == null) {
                    log.warn("BonusConfig '{}' não encontrado para classe '{}'. Pulando bônus de classe.",
                            bonusDefault.bonusNome(), dto.getNome());
                    continue;
                }

                bonusClasses.add(ClasseBonus.builder()
                        .classe(classe)
                        .bonus(bonus)
                        .valorPorNivel(bonusDefault.valorPorNivel())
                        .build());
            }
        }

        if (!bonusClasses.isEmpty()) {
            classeBonusRepository.saveAll(bonusClasses);
            log.debug("{} ClasseBonus entries criadas", bonusClasses.size());
        }

        Map<String, AptidaoConfig> aptidaoMap = aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(AptidaoConfig::getNome, aptidao -> aptidao));
        List<ClasseAptidaoBonus> aptidaoBonus = new ArrayList<>();
        for (ClasseConfigDTO dto : dtos) {
            ClassePersonagem classe = classeMap.get(dto.getNome());
            if (classe == null || dto.getAptidaoBonusDefaults() == null) {
                continue;
            }

            for (ClasseAptidaoBonusDefault aptidaoBonusDefault : dto.getAptidaoBonusDefaults()) {
                AptidaoConfig aptidao = aptidaoMap.get(aptidaoBonusDefault.aptidaoNome());
                if (aptidao == null) {
                    log.warn("AptidaoConfig '{}' não encontrada para classe '{}'. Pulando bônus de aptidão.",
                            aptidaoBonusDefault.aptidaoNome(), dto.getNome());
                    continue;
                }

                aptidaoBonus.add(ClasseAptidaoBonus.builder()
                        .classe(classe)
                        .aptidao(aptidao)
                        .bonus(aptidaoBonusDefault.bonus())
                        .build());
            }
        }

        if (!aptidaoBonus.isEmpty()) {
            classeAptidaoBonusRepository.saveAll(aptidaoBonus);
            log.debug("{} ClasseAptidaoBonus entries criadas", aptidaoBonus.size());
        }
    }

    /** Depois das raças: cada classe de raça passa a aceitar só as dela, e a insólita é marcada. */
    private void ligarRacasDasClasses(List<ClassePersonagem> classes, List<Raca> racas) {
        Map<String, Long> idPorRaca = racas.stream().collect(Collectors.toMap(Raca::getNome, Raca::getId));
        Map<String, ClassePersonagem> porNome = classes.stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, c -> c));
        for (var pronta : classesProntas.get()) {
            ClassePersonagem classe = porNome.get(pronta.nome());
            classe.setRacaIds(pronta.racas().stream()
                    .map(nome -> Objects.requireNonNull(idPorRaca.get(nome),
                            "Raça '" + nome + "' da classe '" + pronta.nome() + "' não está nas raças padrão"))
                    .collect(Collectors.toCollection(ArrayList::new)));
            if (pronta.insolita()) {
                classe.setInsolita(true);
            }
        }
    }

    /**
     * Cria raças padrão para o jogo e seus pontos de bônus por marcos de nível.
     */
    private List<Raca> createRacas(Jogo jogo, List<RacaConfigDTO> dtos) {
        List<Raca> entities = dtos.stream()
                .map(dto -> Raca.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .descricao(dto.getDescricao())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .alturaMin(dto.getAlturaMin())
                        .alturaMax(dto.getAlturaMax())
                        .idadeMin(dto.getIdadeMin())
                        .idadeMax(dto.getIdadeMax())
                        .pesoMin(dto.getPesoMin())
                        .pesoMax(dto.getPesoMax())
                        .coresOlhos(new ArrayList<>(dto.getCoresOlhos()))
                        .coresCabelo(new ArrayList<>(dto.getCoresCabelo()))
                        .coresPele(new ArrayList<>(dto.getCoresPele()))
                        .build())
                .toList();

        List<Raca> saved = racaRepository.saveAll(entities);

        Map<String, Raca> racaMap = saved.stream()
                .collect(Collectors.toMap(Raca::getNome, r -> r));
        List<RacaPontosConfig> pontos = new ArrayList<>();
        for (RacaConfigDTO dto : dtos) {
            Raca raca = racaMap.get(dto.getNome());
            if (raca != null && dto.getPontosConfig() != null) {
                for (var p : dto.getPontosConfig()) {
                    pontos.add(RacaPontosConfig.builder()
                            .raca(raca)
                            .nivel(p.nivel())
                            .pontosAtributo(p.pontosAtributo())
                            .pontosVantagem(p.pontosVantagem())
                            .build());
                }
            }
        }
        if (!pontos.isEmpty()) {
            racaPontosConfigRepository.saveAll(pontos);
            log.debug("{} RacaPontosConfig entries criadas", pontos.size());
        }

        Map<String, ClassePersonagem> classeMap = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, classe -> classe));
        List<RacaClassePermitida> classesPermitidas = new ArrayList<>();
        for (RacaConfigDTO dto : dtos) {
            Raca raca = racaMap.get(dto.getNome());
            if (raca == null || dto.getClassesPermitidas() == null) {
                continue;
            }

            for (RacaClassePermitidaDefault classePermitidaDefault : dto.getClassesPermitidas()) {
                ClassePersonagem classe = classeMap.get(classePermitidaDefault.classeNome());
                if (classe == null) {
                    log.warn("Classe '{}' não encontrada para raça '{}'. Pulando restrição de classe.",
                            classePermitidaDefault.classeNome(), dto.getNome());
                    continue;
                }

                classesPermitidas.add(RacaClassePermitida.builder()
                        .raca(raca)
                        .classe(classe)
                        .build());
            }
        }

        if (!classesPermitidas.isEmpty()) {
            racaClassePermitidaRepository.saveAll(classesPermitidas);
            log.debug("{} RacaClassePermitida entries criadas", classesPermitidas.size());
        }

        log.debug("{} raças criadas", saved.size());
        return saved;
    }

    private void createClasseVantagensPreDefinidas(List<ClassePersonagem> classes,
                                                   List<ClasseConfigDTO> dtos,
                                                   Long jogoId) {
        Map<String, ClassePersonagem> classeMap = classes.stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, classe -> classe));
        Map<String, VantagemConfig> vantagensPorNome = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(VantagemConfig::getNome, vantagem -> vantagem));
        Map<String, VantagemConfig> vantagensPorSigla = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(vantagem -> vantagem.getSigla() != null)
                .collect(Collectors.toMap(VantagemConfig::getSigla, vantagem -> vantagem, (a, b) -> a));

        List<ClasseVantagemPreDefinida> vantagensPreDefinidas = new ArrayList<>();
        for (ClasseConfigDTO dto : dtos) {
            ClassePersonagem classe = classeMap.get(dto.getNome());
            if (classe == null || dto.getVantagemPreDefinidaDefaults() == null) {
                continue;
            }

            for (ClasseVantagemPreDefinidaDefault vantagemDefault : dto.getVantagemPreDefinidaDefaults()) {
                VantagemConfig vantagem = resolveVantagem(vantagensPorNome, vantagensPorSigla,
                        vantagemDefault.vantagemNome(), vantagemDefault.vantagemSigla());
                if (vantagem == null) {
                    log.warn("Vantagem '{}'/'{}' não encontrada para classe '{}'. Pulando vantagem predefinida.",
                            vantagemDefault.vantagemNome(), vantagemDefault.vantagemSigla(), dto.getNome());
                    continue;
                }

                vantagensPreDefinidas.add(ClasseVantagemPreDefinida.builder()
                        .classePersonagem(classe)
                        .vantagemConfig(vantagem)
                        .nivel(vantagemDefault.nivel() != null ? vantagemDefault.nivel() : 1)
                        .build());
            }
        }

        if (!vantagensPreDefinidas.isEmpty()) {
            classeVantagemPreDefinidaRepository.saveAll(vantagensPreDefinidas);
            log.debug("{} ClasseVantagemPreDefinida entries criadas", vantagensPreDefinidas.size());
        }
    }

    private void createRacaVantagensPreDefinidas(List<Raca> racas,
                                                 List<RacaConfigDTO> dtos,
                                                 Long jogoId) {
        Map<String, Raca> racaMap = racas.stream()
                .collect(Collectors.toMap(Raca::getNome, raca -> raca));
        Map<String, VantagemConfig> vantagensPorNome = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(VantagemConfig::getNome, vantagem -> vantagem));
        Map<String, VantagemConfig> vantagensPorSigla = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(vantagem -> vantagem.getSigla() != null)
                .collect(Collectors.toMap(VantagemConfig::getSigla, vantagem -> vantagem, (a, b) -> a));

        List<RacaVantagemPreDefinida> vantagensPreDefinidas = new ArrayList<>();
        for (RacaConfigDTO dto : dtos) {
            Raca raca = racaMap.get(dto.getNome());
            if (raca == null || dto.getVantagemPreDefinidaDefaults() == null) {
                continue;
            }

            for (RacaVantagemPreDefinidaDefault vantagemDefault : dto.getVantagemPreDefinidaDefaults()) {
                VantagemConfig vantagem = resolveVantagem(vantagensPorNome, vantagensPorSigla,
                        vantagemDefault.vantagemNome(), vantagemDefault.vantagemSigla());
                if (vantagem == null) {
                    log.warn("Vantagem '{}'/'{}' não encontrada para raça '{}'. Pulando vantagem racial predefinida.",
                            vantagemDefault.vantagemNome(), vantagemDefault.vantagemSigla(), dto.getNome());
                    continue;
                }

                vantagensPreDefinidas.add(RacaVantagemPreDefinida.builder()
                        .raca(raca)
                        .vantagemConfig(vantagem)
                        .nivel(vantagemDefault.nivel() != null ? vantagemDefault.nivel() : 1)
                        .build());
            }
        }

        if (!vantagensPreDefinidas.isEmpty()) {
            racaVantagemPreDefinidaRepository.saveAll(vantagensPreDefinidas);
            log.debug("{} RacaVantagemPreDefinida entries criadas", vantagensPreDefinidas.size());
        }
    }

    private VantagemConfig resolveVantagem(Map<String, VantagemConfig> vantagensPorNome,
                                           Map<String, VantagemConfig> vantagensPorSigla,
                                           String vantagemNome,
                                           String vantagemSigla) {
        if (vantagemSigla != null && vantagensPorSigla.containsKey(vantagemSigla)) {
            return vantagensPorSigla.get(vantagemSigla);
        }

        if (vantagemNome != null) {
            return vantagensPorNome.get(vantagemNome);
        }

        return null;
    }

    /**
     * Cria bônus raciais (relacionamento N:N entre raças e atributos).
     *
     * @param racas Raças já criadas
     * @param atributos Atributos já criados
     * @param bonusMap Mapa de bônus (key: nome da raça, value: lista de bônus)
     */
    private void createBonusRaciais(List<Raca> racas, List<AtributoConfig> atributos,
                                     Map<String, List<BonusAtributoDTO>> bonusMap) {
        Map<String, Raca> racaMap = new HashMap<>();
        for (Raca raca : racas) {
            racaMap.put(raca.getNome(), raca);
        }

        Map<String, AtributoConfig> atributoMap = new HashMap<>();
        for (AtributoConfig attr : atributos) {
            atributoMap.put(attr.getAbreviacao(), attr);
        }

        List<RacaBonusAtributo> bonusList = new ArrayList<>();
        for (Map.Entry<String, List<BonusAtributoDTO>> entry : bonusMap.entrySet()) {
            String nomeRaca = entry.getKey();
            List<BonusAtributoDTO> bonusDTOs = entry.getValue();

            Raca raca = racaMap.get(nomeRaca);
            if (raca == null) {
                log.warn("Raça '{}' não encontrada. Pulando bônus.", nomeRaca);
                continue;
            }

            for (BonusAtributoDTO bonusDTO : bonusDTOs) {
                AtributoConfig atributo = atributoMap.get(bonusDTO.getAbreviacaoAtributo());

                if (atributo == null) {
                    log.warn("Atributo '{}' não encontrado para bônus racial. Pulando.",
                             bonusDTO.getAbreviacaoAtributo());
                    continue;
                }

                RacaBonusAtributo bonus = RacaBonusAtributo.builder()
                        .raca(raca)
                        .atributo(atributo)
                        .bonus(bonusDTO.getBonus())
                        .build();

                bonusList.add(bonus);
            }
        }

        racaBonusAtributoRepository.saveAll(bonusList);
        log.debug("{} bônus raciais criados", bonusList.size());
    }

    /**
     * Cria dados de prospecção padrão para o jogo.
     */
    private void createProspeccoes(Jogo jogo, List<ProspeccaoConfigDTO> dtos) {
        List<DadoProspeccaoConfig> entities = dtos.stream()
                .map(dto -> DadoProspeccaoConfig.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .numeroFaces(dto.getNumLados())
                        .descricao(dto.getDescricao())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        prospeccaoRepository.saveAll(entities);
        log.debug("{} dados de prospecção criados", entities.size());
    }

    /**
     * Cria gêneros padrão para o jogo.
     */
    private void createGeneros(Jogo jogo, List<GeneroConfigDTO> dtos) {
        List<GeneroConfig> entities = dtos.stream()
                .map(dto -> GeneroConfig.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .descricao(dto.getDescricao())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        generoRepository.saveAll(entities);
        log.debug("{} gêneros criados", entities.size());
    }

    /**
     * Cria índoles padrão para o jogo.
     */
    private void createIndoles(Jogo jogo, List<IndoleConfigDTO> dtos) {
        List<IndoleConfig> entities = dtos.stream()
                .map(dto -> IndoleConfig.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .descricao(dto.getDescricao())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        indoleRepository.saveAll(entities);
        log.debug("{} índoles criadas", entities.size());
    }

    /**
     * Cria níveis de presença padrão para o jogo.
     */
    private void createPresencas(Jogo jogo, List<PresencaConfigDTO> dtos) {
        List<PresencaConfig> entities = dtos.stream()
                .map(dto -> PresencaConfig.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .descricao(dto.getDescricao())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        presencaRepository.saveAll(entities);
        log.debug("{} presenças criadas", entities.size());
    }

    /**
     * Cria membros do corpo padrão para o jogo.
     */
    private void createMembrosCorpo(Jogo jogo, List<MembroCorpoConfigDTO> dtos) {
        List<MembroCorpoConfig> entities = dtos.stream()
                .map(dto -> MembroCorpoConfig.builder()
                        .jogo(jogo)
                        .nome(dto.getNome())
                        .porcentagemVida(dto.getPorcentagemVida())
                        .ordemExibicao(dto.getOrdemExibicao())
                        .build())
                .toList();

        membroCorpoRepository.saveAll(entities);
        log.debug("{} membros do corpo criados", entities.size());
    }

    /**
     * Cria vantagens padrão para o jogo.
     * As vantagens são associadas às categorias criadas anteriormente.
     *
     * @param jogo        Jogo alvo
     * @param categorias  Mapa de nome → CategoriaVantagem (criadas por createCategoriasVantagem)
     * @param dtos        Lista de DTOs de vantagem
     */
    private void createVantagens(Jogo jogo, Map<String, CategoriaVantagem> categorias, List<VantagemConfigDTO> dtos) {
        List<VantagemConfig> entities = dtos.stream()
                .map(dto -> {
                    CategoriaVantagem categoria = dto.getCategoriaNome() != null
                            ? categorias.get(dto.getCategoriaNome())
                            : null;
                    TipoVantagem tipo = dto.getTipoVantagem() != null
                            ? TipoVantagem.valueOf(dto.getTipoVantagem())
                            : TipoVantagem.VANTAGEM;
                    return VantagemConfig.builder()
                            .jogo(jogo)
                            .nome(dto.getNome())
                            .sigla(dto.getSigla())
                            .descricao(dto.getDescricao())
                            .nivelMaximo(dto.getNivelMaximoVantagem() != null ? dto.getNivelMaximoVantagem() : 1)
                            .formulaCusto(dto.getFormulaCusto() != null ? dto.getFormulaCusto() : "0")
                            .descricaoEfeito(dto.getValorBonusFormula())
                            .tipoVantagem(tipo)
                            .permiteEscolhaJogador(Boolean.TRUE.equals(dto.getPermiteEscolhaJogador()))
                            .pontosDevolvidos(dto.getPontosDevolvidos() != null ? dto.getPontosDevolvidos() : 0)
                            .categoriaVantagem(categoria)
                            .ordemExibicao(dto.getOrdemExibicao() != null ? dto.getOrdemExibicao() : 0)
                             .build();
                 })
                 .toList();

        List<VantagemConfig> saved = vantagemRepository.saveAll(entities);
        log.debug("{} vantagens criadas", saved.size());

        Map<String, VantagemConfig> vantagemMap = saved.stream()
                .collect(Collectors.toMap(VantagemConfig::getSigla, vantagem -> vantagem, (a, b) -> a));
        Map<String, BonusConfig> bonusMap = bonusConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(BonusConfig::getNome, bonus -> bonus));
        Map<String, AtributoConfig> atributoMap = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(AtributoConfig::getAbreviacao, atributo -> atributo));
        Map<String, AptidaoConfig> aptidaoMap = aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(AptidaoConfig::getNome, aptidao -> aptidao));
        Map<String, MembroCorpoConfig> membroMap = membroCorpoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(MembroCorpoConfig::getNome, membro -> membro));

        List<VantagemEfeito> efeitos = new ArrayList<>();
        for (VantagemConfigDTO dto : dtos) {
            VantagemConfig vantagem = vantagemMap.get(dto.getSigla());
            if (vantagem == null || dto.getEfeitos() == null || dto.getEfeitos().isEmpty()) {
                continue;
            }

            for (VantagemEfeitoDefault efeitoDto : dto.getEfeitos()) {
                VantagemEfeito efeito = buildVantagemEfeito(efeitoDto, vantagem, bonusMap, atributoMap, aptidaoMap, membroMap);
                if (efeito != null) {
                    efeitos.add(efeito);
                }
            }
        }

        if (!efeitos.isEmpty()) {
            vantagemEfeitoRepository.saveAll(efeitos);
            log.debug("{} efeitos de vantagem criados", efeitos.size());
        }

        Map<String, BonusConfig> bonusPorSigla = bonusMap.values().stream().filter(b -> b.getSigla() != null)
                .collect(Collectors.toMap(BonusConfig::getSigla, b -> b, (a, b) -> a));
        List<VantagemPreRequisito> preRequisitos = new ArrayList<>();
        for (VantagemConfigDTO dto : dtos) {
            VantagemConfig vantagem = vantagemMap.get(dto.getSigla());
            if (vantagem == null || dto.getPreRequisitos() == null || dto.getPreRequisitos().isEmpty()) {
                continue;
            }

            for (VantagemPreRequisitoDefault preRequisitoDto : dto.getPreRequisitos()) {
                if (preRequisitoDto.tipo() != TipoPreRequisito.VANTAGEM) {
                    AtributoConfig atributo = preRequisitoDto.tipo() == TipoPreRequisito.ATRIBUTO
                            ? atributoMap.get(preRequisitoDto.alvoSigla()) : null;
                    BonusConfig bonus = preRequisitoDto.tipo() == TipoPreRequisito.BONUS
                            ? bonusPorSigla.get(preRequisitoDto.alvoSigla()) : null;
                    if (preRequisitoDto.alvoSigla() != null && atributo == null && bonus == null) {
                        log.warn("Alvo '{}' não encontrado para '{}'. Pulando pré-requisito.",
                                preRequisitoDto.alvoSigla(), vantagem.getNome());
                        continue;
                    }
                    preRequisitos.add(VantagemPreRequisito.builder()
                            .vantagem(vantagem)
                            .tipo(preRequisitoDto.tipo())
                            .atributo(atributo)
                            .bonus(bonus)
                            .valorMinimo(preRequisitoDto.valorMinimo())
                            .build());
                    continue;
                }
                VantagemConfig requisito = vantagemMap.get(preRequisitoDto.requisitoSigla());
                if (requisito == null) {
                    log.warn("Vantagem requisito '{}' não encontrada para '{}'. Pulando pré-requisito.",
                            preRequisitoDto.requisitoSigla(), vantagem.getNome());
                    continue;
                }

                preRequisitos.add(VantagemPreRequisito.builder()
                        .vantagem(vantagem)
                        .requisito(requisito)
                        .nivelMinimo(preRequisitoDto.nivelMinimo() != null ? preRequisitoDto.nivelMinimo() : 1)
                        .build());
            }
        }

        if (!preRequisitos.isEmpty()) {
            vantagemPreRequisitoRepository.saveAll(preRequisitos);
            log.debug("{} pré-requisitos de vantagem criados", preRequisitos.size());
        }
    }

    private VantagemEfeito buildVantagemEfeito(VantagemEfeitoDefault dto,
                                               VantagemConfig vantagem,
                                               Map<String, BonusConfig> bonusMap,
                                               Map<String, AtributoConfig> atributoMap,
                                               Map<String, AptidaoConfig> aptidaoMap,
                                               Map<String, MembroCorpoConfig> membroMap) {
        VantagemEfeito.VantagemEfeitoBuilder builder = VantagemEfeito.builder()
                .vantagemConfig(vantagem)
                .tipoEfeito(dto.tipoEfeito())
                .valorFixo(dto.valorFixo())
                .valorPorNivel(dto.valorPorNivel())
                .formula(dto.formula())
                .descricaoEfeito(dto.descricaoEfeito())
                .dadoNome(dto.dadoNome())
                .dadoFaces(dto.dadoFaces())
                .dadoReinicia(dto.dadoReinicia());

        if (dto.bonusAlvoNome() != null) {
            BonusConfig bonus = bonusMap.get(dto.bonusAlvoNome());
            if (bonus == null) {
                log.warn("BonusConfig '{}' não encontrado para efeito da vantagem '{}'. Pulando efeito.",
                        dto.bonusAlvoNome(), vantagem.getNome());
                return null;
            }
            builder.bonusAlvo(bonus);
        }

        if (dto.atributoAlvoSigla() != null) {
            AtributoConfig atributo = atributoMap.get(dto.atributoAlvoSigla());
            if (atributo == null) {
                log.warn("AtributoConfig '{}' não encontrado para efeito da vantagem '{}'. Pulando efeito.",
                        dto.atributoAlvoSigla(), vantagem.getNome());
                return null;
            }
            builder.atributoAlvo(atributo);
        }

        if (dto.aptidaoAlvoNome() != null) {
            AptidaoConfig aptidao = aptidaoMap.get(dto.aptidaoAlvoNome());
            if (aptidao == null) {
                log.warn("AptidaoConfig '{}' não encontrada para efeito da vantagem '{}'. Pulando efeito.",
                        dto.aptidaoAlvoNome(), vantagem.getNome());
                return null;
            }
            builder.aptidaoAlvo(aptidao);
        }

        if (dto.membroAlvoNome() != null) {
            MembroCorpoConfig membro = membroMap.get(dto.membroAlvoNome());
            if (membro == null) {
                log.warn("MembroCorpoConfig '{}' não encontrado para efeito da vantagem '{}'. Pulando efeito.",
                        dto.membroAlvoNome(), vantagem.getNome());
                return null;
            }
            builder.membroAlvo(membro);
        }

        return builder.build();
    }

    /**
     * Cria raridades de itens padrão para o jogo.
     *
     * @return Mapa nome → RaridadeItemConfig salvo (para uso em createItens)
     */
    private Map<String, RaridadeItemConfig> createRaridades(Jogo jogo, List<RaridadeItemConfigDefault> dtos) {
        List<RaridadeItemConfig> entities = dtos.stream()
                .map(dto -> montagemDeItem.raridade(jogo, dto))
                .toList();

        List<RaridadeItemConfig> saved = raridadeItemConfigRepository.saveAll(entities);
        log.debug("{} raridades de itens criadas", saved.size());
        return saved.stream().collect(Collectors.toMap(RaridadeItemConfig::getNome, r -> r));
    }

    /**
     * Cria tipos de itens padrão para o jogo.
     *
     * @return Mapa nome → TipoItemConfig salvo (para uso em createItens)
     */
    private Map<String, TipoItemConfig> createTipos(Jogo jogo, List<TipoItemConfigDefault> dtos) {
        List<TipoItemConfig> entities = dtos.stream()
                .map(dto -> montagemDeItem.tipo(jogo, dto))
                .toList();

        List<TipoItemConfig> saved = tipoItemConfigRepository.saveAll(entities);
        log.debug("{} tipos de itens criados", saved.size());
        return saved.stream().collect(Collectors.toMap(TipoItemConfig::getNome, t -> t));
    }

    /**
     * Cria itens padrão para o jogo, resolvendo referências por nome a raridades, tipos, bônus e atributos.
     *
     * <p>Para efeitos do tipo BONUS_DERIVADO, busca o BonusConfig pelo nome no mapa de bônus.
     * Para efeitos do tipo BONUS_ATRIBUTO, busca o AtributoConfig pela abreviação no mapa de atributos.
     * Para BONUS_VIDA e BONUS_ESSENCIA, não há FK de alvo — apenas valorFixo.</p>
     *
     * @param raridadeMap  Mapa nome → RaridadeItemConfig (criado por createRaridades)
     * @param tipoMap      Mapa nome → TipoItemConfig (criado por createTipos)
     * @param bonusMap     Mapa nome → BonusConfig (criado por createBonus)
     * @param atributoMap  Mapa abreviação → AtributoConfig (construído de createAtributos)
     * @param aptidaoMap   Mapa nome → AptidaoConfig (criado por createAptidoes)
     */
    private Map<String, ItemConfig> createItens(Jogo jogo,
                              Map<String, RaridadeItemConfig> raridadeMap,
                              Map<String, TipoItemConfig> tipoMap,
                              Map<String, BonusConfig> bonusMap,
                              Map<String, AtributoConfig> atributoMap,
                              Map<String, AptidaoConfig> aptidaoMap,
                              List<ItemConfigDefault> dtos,
                              MoedaConfig moedaDosPrecos) {
        List<ItemConfig> items = new ArrayList<>();

        for (ItemConfigDefault dto : dtos) {
            RaridadeItemConfig raridade = raridadeMap.get(dto.raridadeNome());
            if (raridade == null) {
                log.warn("Raridade '{}' não encontrada para item '{}'. Pulando.", dto.raridadeNome(), dto.nome());
                continue;
            }

            TipoItemConfig tipo = tipoMap.get(dto.tipoNome());
            if (tipo == null) {
                log.warn("Tipo '{}' não encontrado para item '{}'. Pulando.", dto.tipoNome(), dto.nome());
                continue;
            }

            List<String> avisos = new ArrayList<>();
            ItemConfig item = montagemDeItem.item(jogo, dto, raridade, tipo,
                    new MontagemDeItem.Alvos(bonusMap, atributoMap, aptidaoMap), avisos);
            item.setValor(ItensDoPadraoService.preco(dto, moedaDosPrecos).valor());
            items.add(item);
            avisos.forEach(aviso -> log.warn("Item '{}': {}", dto.nome(), aviso));
        }

        List<ItemConfig> saved = itemConfigRepository.saveAll(items);
        log.debug("{} itens criados", saved.size());
        return saved.stream().collect(Collectors.toMap(ItemConfig::getNome, item -> item));
    }

    /** Também para o jogo antigo que ainda não tem kit nenhum. */
    public void createKitsDeAventureiro(Jogo jogo, Map<String, ItemConfig> itens) {
        List<KitConfig> kits = CatalogoPadraoDeItens.kitsDeAventureiro().stream().map(dto -> {
            KitConfig kit = KitConfig.builder().jogo(jogo).nome(dto.nome()).descricao(dto.descricao())
                    .icone(dto.icone()).ordemExibicao(dto.ordemExibicao()).build();
            for (CatalogoPadraoDeItens.Linha linha : dto.pecas()) {
                ItemConfig item = itens.get(linha.item());
                if (item == null) {
                    log.warn("Kit '{}': item '{}' não encontrado. Pulando a peça.", dto.nome(), linha.item());
                    continue;
                }
                kit.getPecas().add(KitItem.builder().kit(kit).itemConfig(item).quantidade(linha.quantidade())
                        .ordem(kit.getPecas().size() + 1).build());
            }
            return kit;
        }).toList();
        kitRepository.saveAll(kits);
    }

    private void createKits(List<ClassePersonagem> classes, Map<String, ItemConfig> itens,
                            List<DefaultKitsProvider.ItemDeKit> defaultKits) {
        Map<String, ClassePersonagem> porNome = classes.stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, classe -> classe));
        List<ClasseEquipamentoInicial> linhas = new ArrayList<>();
        for (DefaultKitsProvider.ItemDeKit kit : defaultKits) {
            ClassePersonagem classe = porNome.get(kit.classe());
            ItemConfig item = itens.get(kit.item());
            if (classe == null || item == null) {
                log.warn("Kit inicial: classe '{}' ou item '{}' não encontrado. Pulando.", kit.classe(), kit.item());
                continue;
            }
            linhas.add(ClasseEquipamentoInicial.builder()
                    .classe(classe)
                    .itemConfig(item)
                    .obrigatorio(kit.grupo() == null)
                    .grupoEscolha(kit.grupo())
                    .quantidade(kit.quantidade())
                    .build());
        }
        classeEquipamentoRepository.saveAll(linhas);
    }
}
