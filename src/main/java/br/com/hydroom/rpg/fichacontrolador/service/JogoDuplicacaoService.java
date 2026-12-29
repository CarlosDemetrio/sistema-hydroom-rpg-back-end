package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.mapper.PecasDoKit;
import br.com.hydroom.rpg.fichacontrolador.repository.CompanheiroModeloConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.FaixaCarga;
import java.util.ArrayList;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.Optional;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Service responsável pela duplicação de jogos com todas as configurações.
 * NÃO copia fichas nem participantes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JogoDuplicacaoService {

    private final JogoRepository jogoRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;

    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final DadoProspeccaoConfigRepository dadoProspeccaoRepository;
    private final GeneroConfigRepository generoRepository;
    private final IndoleConfigRepository indoleRepository;
    private final MembroCorpoConfigRepository membroCorpoRepository;
    private final MoedaConfigRepository moedaRepository;
    private final DinheiroInicialRepository dinheiroRepository;
    private final ConfiguracaoNivelRepository nivelRepository;
    private final PresencaConfigRepository presencaRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final TipoAptidaoRepository tipoAptidaoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final CategoriaVantagemRepository categoriaRepository;
    private final VantagemEfeitoRepository efeitoRepository;
    private final VantagemPreRequisitoRepository preRequisitoRepository;
    private final AptidaoRequisitoRepository aptidaoRequisitoRepository;
    private final PontosVantagemConfigRepository pontosVantagemRepository;
    private final ClasseBonusRepository classeBonusRepository;
    private final ClasseAptidaoBonusRepository classeAptidaoBonusRepository;
    private final ClassePontosConfigRepository classePontosRepository;
    private final ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    private final ClasseEquipamentoInicialRepository equipamentoRepository;
    private final RacaEquipamentoInicialRepository racaEquipamentoRepository;
    private final RacaBonusAtributoRepository racaBonusRepository;
    private final RacaClassePermitidaRepository racaClasseRepository;
    private final RacaPontosConfigRepository racaPontosRepository;
    private final RacaVantagemPreDefinidaRepository racaVantagemRepository;
    private final RaridadeItemConfigRepository raridadeRepository;
    private final TipoItemConfigRepository tipoItemRepository;
    private final ItemConfigRepository itemRepository;
    private final KitConfigRepository kitRepository;
    private final ItemEfeitoRepository itemEfeitoRepository;
    private final ItemRequisitoRepository itemRequisitoRepository;
    private final HabilidadeConfigRepository habilidadeRepository;
    private final BadalarConfigRepository badalarRepository;
    private final NpcDificuldadeConfigRepository npcRepository;
    private final RegrasJogoRepository regrasJogoRepository;
    private final CompanheiroModeloConfigRepository companheiroModeloRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final ImagemDeCadastroService imagens;

    /**
     * Duplica um jogo com todas as suas configurações.
     * O usuário atual torna-se o MESTRE do novo jogo.
     *
     * @param jogoOrigemId ID do jogo a ser duplicado
     * @param novoNome     Nome do novo jogo
     * @return Novo jogo criado
     */
    @Transactional
    public Jogo duplicar(Long jogoOrigemId, String novoNome) {
        Usuario mestreAtual = getUsuarioAtual();

        // 1. Verificar que o jogo origem existe e o usuário tem acesso
        Jogo jogoOrigem = jogoRepository.findById(jogoOrigemId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoOrigemId));

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoOrigemId, mestreAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre do jogo pode duplicá-lo.");
        }

        // Sem a trava, tirar uma imagem durante a cópia apagaria o arquivo que ela acabou de herdar
        imagens.travarDoJogo(Raca.class, jogoOrigemId);
        imagens.travarDoJogo(ItemConfig.class, jogoOrigemId);

        // 2. Criar o novo jogo
        Jogo novoJogo = Jogo.builder()
                .nome(novoNome)
                .descricao(jogoOrigem.getDescricao())
                .jogoAtivo(false)
                // Jogo novo não recebe o conteúdo pronto depois: é a cópia do que o Mestre deixou
                .habilidadesProntasEm(java.time.LocalDateTime.now())
                .classesRaciaisProntasEm(jogoOrigem.getClassesRaciaisProntasEm())
                .classesComunsRetiradasEm(jogoOrigem.getClassesComunsRetiradasEm())
                .itensPorAtributoEm(jogoOrigem.getItensPorAtributoEm())
                .kitAntigoTrocadoEm(jogoOrigem.getKitAntigoTrocadoEm())
                .build();
        novoJogo = jogoRepository.save(novoJogo);
        log.info("Novo jogo criado: ID={}, nome='{}'", novoJogo.getId(), novoJogo.getNome());

        // 3. Criar participação do mestre no novo jogo
        JogoParticipante participacao = JogoParticipante.builder()
                .jogo(novoJogo)
                .usuario(mestreAtual)
                .role(RoleJogo.MESTRE)
                .status(StatusParticipante.APROVADO)
                .build();
        jogoParticipanteRepository.save(participacao);

        // 4. Copiar todas as configurações (mapas id antigo -> entidade nova para religar as referências)
        var atributos = copiarAtributos(jogoOrigemId, novoJogo);
        var tiposAptidao = copiarTiposAptidao(jogoOrigemId, novoJogo);
        var aptidoes = copiarAptidoes(jogoOrigemId, novoJogo, tiposAptidao);
        var bonus = copiarBonus(jogoOrigemId, novoJogo);
        var classes = copiarClasses(jogoOrigemId, novoJogo);
        var dados = copiarDadosProspeccao(jogoOrigemId, novoJogo);
        copiarGeneros(jogoOrigemId, novoJogo);
        copiarIndoles(jogoOrigemId, novoJogo);
        var membros = copiarMembrosCorpo(jogoOrigemId, novoJogo);
        copiarNiveis(jogoOrigemId, novoJogo);
        copiarPresencas(jogoOrigemId, novoJogo);
        var racas = copiarRacas(jogoOrigemId, novoJogo);
        ligarRacasDasClasses(jogoOrigemId, classes, racas);
        var categorias = copiarCategorias(jogoOrigemId, novoJogo);
        var vantagens = copiarVantagens(jogoOrigemId, novoJogo, categorias);
        copiarEfeitos(vantagens, atributos, aptidoes, bonus, membros);
        copiarPreRequisitos(vantagens, racas, classes, atributos, aptidoes, bonus);
        copiarRequisitosDeAptidao(vantagens, racas, classes, atributos, aptidoes);
        copiarPontosVantagem(jogoOrigemId, novoJogo);
        copiarSubRecursosDeClasse(classes, bonus, aptidoes, vantagens);
        copiarSubRecursosDeRaca(racas, atributos, classes, vantagens);
        var raridades = copiarRaridades(jogoOrigemId, novoJogo);
        var tiposItem = copiarTiposItem(jogoOrigemId, novoJogo);
        var itens = copiarItens(jogoOrigemId, novoJogo, raridades, tiposItem);
        copiarEquipamentoInicial(classes, itens);
        copiarEquipamentoInicialDasRacas(racas, itens);
        copiarKits(jogoOrigemId, novoJogo, itens);
        var habilidades = copiarHabilidades(jogoOrigemId, novoJogo, classes);
        copiarBadalares(jogoOrigemId, novoJogo);
        var moedas = copiarMoedas(jogoOrigemId, novoJogo);
        copiarDinheiroInicial(classes, racas, moedas, novoJogo);
        copiarDificuldadesNpc(jogoOrigemId, novoJogo, atributos);
        copiarModelosDeCompanheiro(jogoOrigemId, novoJogo, atributos);
        copiarRegras(jogoOrigemId, novoJogo, atributos, aptidoes, bonus, dados);
        var condicoes = copiarCondicoes(jogoOrigemId, novoJogo, atributos, aptidoes, bonus);
        // Depois das habilidades e das condições: o item pode dar qualquer uma delas
        copiarEfeitosERequisitosDeItens(itens, atributos, aptidoes, bonus, vantagens, condicoes, habilidades);

        log.info("Jogo duplicado com sucesso: origem={}, novo={}", jogoOrigemId, novoJogo.getId());
        return novoJogo;
    }

    /** Copia os registros não excluídos e devolve o mapa id antigo -> cópia. */
    private void copiarRegras(Long jogoOrigemId, Jogo novoJogo, Map<Long, AtributoConfig> atributos,
                              Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus,
                              Map<Long, DadoProspeccaoConfig> dados) {
        regrasJogoRepository.findByJogoId(jogoOrigemId).ifPresent(origem ->
                regrasJogoRepository.save(RegrasJogo.builder()
                        .jogo(novoJogo)
                        .partesDesligadas(new LinkedHashSet<>(origem.getPartesDesligadas()))
                        .danoMembroAfetaVidaTotal(origem.getDanoMembroAfetaVidaTotal())
                        .danoExcedenteContinua(origem.getDanoExcedenteContinua())
                        .modoCustoVantagem(origem.getModoCustoVantagem())
                        .renascidoCumpreNivelDoItem(origem.getRenascidoCumpreNivelDoItem())
                        .subirNivelRecupera(origem.getSubirNivelRecupera())
                        .dadoTeste(origem.getDadoTeste())
                        .entradaComAprovacao(origem.getEntradaComAprovacao())
                        .evolucaoCompanheiro(origem.getEvolucaoCompanheiro())
                        .limiteCompanheiros(origem.getLimiteCompanheiros())
                        .entregaHabilidade(origem.getEntregaHabilidade())
                        .jogadoresPassamItens(origem.getJogadoresPassamItens())
                        .jogadorRedistribuiPontos(origem.getJogadorRedistribuiPontos())
                        .modoPegarItem(origem.getModoPegarItem())
                        .jogadorSomaDinheiro(origem.getJogadorSomaDinheiro())
                        .jogadorCuraTudo(origem.getJogadorCuraTudo())
                        .jogadorVeItensDoMestre(origem.getJogadorVeItensDoMestre())
                        .numeroSorteTravado(origem.getNumeroSorteTravado())
                        .influenciaLigada(origem.getInfluenciaLigada())
                        .influencia(origem.getInfluencia())
                        .conflito(origem.getConflito())
                        .badalaresLigados(origem.getBadalaresLigados())
                        .mesaOnlineLigada(origem.getMesaOnlineLigada())
                        .etapasRenascimento(religarEtapas(origem.getEtapasRenascimento(), dados))
                        .etapasAscensao(religarEtapas(origem.getEtapasAscensao(), dados))
                        .gloriaPorCiclo(origem.getGloriaPorCiclo())
                        .gloriaParaAscender(origem.getGloriaParaAscender())
                        .ganhaCom20(origem.getGanhaCom20())
                        .perdeNoFim(origem.getPerdeNoFim())
                        .renascerDadoBase(origem.getRenascerDadoBase())
                        .renascerPontosVantagem(origem.getRenascerPontosVantagem())
                        .renascerPontosOutros(origem.getRenascerPontosOutros())
                        .renascerXpAMais(origem.getRenascerXpAMais())
                        .tabelaNpc(new ArrayList<>(origem.getTabelaNpc()))
                        .atributoVida(naCopia(origem.getAtributoVida(), atributos))
                        .atributoEssencia(naCopia(origem.getAtributoEssencia(), atributos))
                        .atributoCarga(naCopia(origem.getAtributoCarga(), atributos))
                        .faixasCarga(religarFaixas(origem.getFaixasCarga(), atributos, aptidoes, bonus))
                        .build()));
    }

    private static List<EtapaRenascimento> religarEtapas(List<EtapaRenascimento> etapas,
                                                         Map<Long, DadoProspeccaoConfig> dados) {
        return etapas == null ? null : etapas.stream()
                .map(e -> {
                    DadoProspeccaoConfig novo = e.dadoId() == null ? null : dados.get(e.dadoId());
                    return new EtapaRenascimento(novo == null ? null : novo.getId(), e.maximo());
                })
                .toList();
    }

    private static AtributoConfig naCopia(AtributoConfig original, Map<Long, AtributoConfig> atributos) {
        return original != null ? atributos.get(original.getId()) : null;
    }

    private Map<Long, CondicaoConfig> copiarCondicoes(Long jogoOrigemId, Jogo novoJogo,
            Map<Long, AtributoConfig> atributos, Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus) {
        Map<Long, CondicaoConfig> copias = new java.util.HashMap<>();
        for (CondicaoConfig original : condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId)) {
            List<EfeitoAlvo> efeitos = new ArrayList<>();
            for (EfeitoAlvo e : original.getEfeitos()) {
                if (!e.getAlvo().temConfig()) {
                    efeitos.add(new EfeitoAlvo(e.getAlvo(), null, e.getValor()));
                    continue;
                }
                Long novo = idNaCopia(e.getAlvo(), e.getAlvoConfigId(), atributos, aptidoes, bonus);
                if (novo != null) {
                    efeitos.add(new EfeitoAlvo(e.getAlvo(), novo, e.getValor()));
                }
            }
            copias.put(original.getId(), condicaoRepository.save(CondicaoConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .cor(original.getCor())
                    .duracaoTipo(original.getDuracaoTipo())
                    .duracaoRodadas(original.getDuracaoRodadas())
                    .acumula(original.getAcumula())
                    .jogadorPodeAplicar(original.getJogadorPodeAplicar())
                    .danoPorRodada(original.getDanoPorRodada())
                    .ordemExibicao(original.getOrdemExibicao())
                    .efeitos(efeitos)
                    .build()));
        }
        return copias;
    }

    private static Long idNaCopia(AlvoEfeito alvo, Long id, Map<Long, AtributoConfig> atributos,
                                  Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus) {
        return switch (alvo) {
            case ATRIBUTO -> Optional.ofNullable(atributos.get(id)).map(AtributoConfig::getId).orElse(null);
            case APTIDAO -> Optional.ofNullable(aptidoes.get(id)).map(AptidaoConfig::getId).orElse(null);
            case BONUS -> Optional.ofNullable(bonus.get(id)).map(BonusConfig::getId).orElse(null);
            case VIDA, ESSENCIA, AMEACA -> null;
        };
    }

    /** Troca o id do alvo pelo da cópia; alvo excluído fica de fora. */
    private List<FaixaCarga> religarFaixas(List<FaixaCarga> faixas, Map<Long, AtributoConfig> atributos,
                                           Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus) {
        List<FaixaCarga> copias = new ArrayList<>();
        for (FaixaCarga faixa : faixas) {
            List<FaixaCarga.Penalidade> penalidades = new ArrayList<>();
            for (FaixaCarga.Penalidade p : faixa.penalidades()) {
                if (!p.alvo().temConfig()) {
                    penalidades.add(p);
                    continue;
                }
                Long novo = idNaCopia(p.alvo(), p.alvoConfigId(), atributos, aptidoes, bonus);
                if (novo != null) {
                    penalidades.add(new FaixaCarga.Penalidade(p.alvo(), novo, p.valor()));
                }
            }
            if (!penalidades.isEmpty()) {
                copias.add(new FaixaCarga(faixa.aPartirDe(), penalidades));
            }
        }
        return copias;
    }

    private <T extends BaseEntity> Map<Long, T> copiar(List<T> originais, Function<T, Long> id, UnaryOperator<T> copiador) {
        Map<Long, T> copias = new LinkedHashMap<>();
        for (T original : ativos(originais)) {
            copias.put(id.apply(original), copiador.apply(original));
        }
        return copias;
    }

    private <T extends BaseEntity> List<T> ativos(List<T> lista) {
        return lista.stream().filter(BaseEntity::isActive).toList();
    }

    private Map<Long, AtributoConfig> copiarAtributos(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), AtributoConfig::getId, original -> atributoRepository.save(AtributoConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .abreviacao(original.getAbreviacao())
                    .descricao(original.getDescricao())
                    .formulaImpeto(original.getFormulaImpeto())
                    .descricaoImpeto(original.getDescricaoImpeto())
                    .valorMinimo(original.getValorMinimo())
                    .valorMaximo(original.getValorMaximo())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, TipoAptidao> copiarTiposAptidao(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(tipoAptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), TipoAptidao::getId, original -> tipoAptidaoRepository.save(TipoAptidao.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, AptidaoConfig> copiarAptidoes(Long jogoOrigemId, Jogo novoJogo, Map<Long, TipoAptidao> tipos) {
        Map<Long, AptidaoConfig> copias = new LinkedHashMap<>();
        for (AptidaoConfig original : ativos(aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId))) {
            TipoAptidao tipo = tipos.get(original.getTipoAptidao().getId());
            if (tipo == null) {
                log.warn("Aptidão '{}' ignorada: tipo de aptidão excluído.", original.getNome());
                continue;
            }
            copias.put(original.getId(), aptidaoRepository.save(AptidaoConfig.builder()
                    .jogo(novoJogo)
                    .tipoAptidao(tipo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
        }
        return copias;
    }

    private Map<Long, BonusConfig> copiarBonus(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), BonusConfig::getId, original -> bonusRepository.save(BonusConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .sigla(original.getSigla())
                    .formulaBase(original.getFormulaBase())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, ClassePersonagem> copiarClasses(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(classeRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), ClassePersonagem::getId, original -> classeRepository.save(ClassePersonagem.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .insolita(original.getInsolita())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    /**
     * Segunda passada: as raças são copiadas depois das classes. A classe que perde todas as raças fica de
     * fora, para não virar aberta a todos.
     */
    private void ligarRacasDasClasses(Long jogoOrigemId, Map<Long, ClassePersonagem> classes, Map<Long, Raca> racas) {
        for (ClassePersonagem original : classeRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId)) {
            ClassePersonagem copia = classes.get(original.getId());
            if (copia == null || original.getRacaIds().isEmpty()) {
                continue;
            }
            List<Long> delas = original.getRacaIds().stream().map(racas::get).filter(Objects::nonNull)
                    .map(Raca::getId).collect(Collectors.toCollection(ArrayList::new));
            if (delas.isEmpty()) {
                log.warn("Duplicação: classe '{}' fica de fora, nenhuma das raças dela foi copiada", copia.getNome());
                classes.remove(original.getId());
                classeRepository.delete(copia);
            } else {
                copia.setRacaIds(delas);
            }
        }
    }

    private Map<Long, DadoProspeccaoConfig> copiarDadosProspeccao(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(dadoProspeccaoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), DadoProspeccaoConfig::getId, original -> dadoProspeccaoRepository.save(DadoProspeccaoConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .numeroFaces(original.getNumeroFaces())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, GeneroConfig> copiarGeneros(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(generoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), GeneroConfig::getId, original -> generoRepository.save(GeneroConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, IndoleConfig> copiarIndoles(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(indoleRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), IndoleConfig::getId, original -> indoleRepository.save(IndoleConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, MembroCorpoConfig> copiarMembrosCorpo(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(membroCorpoRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), MembroCorpoConfig::getId, original -> membroCorpoRepository.save(MembroCorpoConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .porcentagemVida(original.getPorcentagemVida())
                    .posicao(original.getPosicao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, NivelConfig> copiarNiveis(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(nivelRepository.findByJogoIdOrderByNivel(jogoOrigemId), NivelConfig::getId, original -> nivelRepository.save(NivelConfig.builder()
                    .jogo(novoJogo)
                    .nivel(original.getNivel())
                    .xpNecessaria(original.getXpNecessaria())
                    .pontosAtributo(original.getPontosAtributo())
                    .pontosAptidao(original.getPontosAptidao())
                    .limitadorAtributo(original.getLimitadorAtributo())
                    .permitirRenascimento(original.getPermitirRenascimento())
                    .build()));
    }

    private Map<Long, PresencaConfig> copiarPresencas(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(presencaRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), PresencaConfig::getId, original -> presencaRepository.save(PresencaConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, Raca> copiarRacas(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(racaRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), Raca::getId, original -> racaRepository.save(Raca.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .alturaMin(original.getAlturaMin())
                    .alturaMax(original.getAlturaMax())
                    .idadeMin(original.getIdadeMin())
                    .idadeMax(original.getIdadeMax())
                    .pesoMin(original.getPesoMin())
                    .pesoMax(original.getPesoMax())
                    .coresOlhos(new ArrayList<>(original.getCoresOlhos()))
                    .coresCabelo(new ArrayList<>(original.getCoresCabelo()))
                    .coresPele(new ArrayList<>(original.getCoresPele()))
                    .imagem(mesmaImagem(original.getImagem()))
                    .build()));
    }

    private Map<Long, CategoriaVantagem> copiarCategorias(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(categoriaRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), CategoriaVantagem::getId, original -> categoriaRepository.save(CategoriaVantagem.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .cor(original.getCor())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build()));
    }

    private Map<Long, VantagemConfig> copiarVantagens(Long jogoOrigemId, Jogo novoJogo,
                                                      Map<Long, CategoriaVantagem> categorias) {
        return copiar(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), VantagemConfig::getId,
                original -> vantagemRepository.save(VantagemConfig.builder()
                        .jogo(novoJogo)
                        .nome(original.getNome())
                        .descricao(original.getDescricao())
                        .sigla(original.getSigla())
                        .nivelMaximo(original.getNivelMaximo())
                        .formulaCusto(original.getFormulaCusto())
                        .descricaoEfeito(original.getDescricaoEfeito())
                        .tipoVantagem(original.getTipoVantagem())
                        .permiteEscolhaJogador(original.getPermiteEscolhaJogador())
                        .pontosDevolvidos(original.getPontosDevolvidos())
                        .soDeItem(original.getSoDeItem())
                        .categoriaVantagem(original.getCategoriaVantagem() == null ? null
                                : categorias.get(original.getCategoriaVantagem().getId()))
                        .ordemExibicao(original.getOrdemExibicao())
                        .build()));
    }

    private void copiarEfeitos(Map<Long, VantagemConfig> vantagens, Map<Long, AtributoConfig> atributos,
                               Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus,
                               Map<Long, MembroCorpoConfig> membros) {
        vantagens.forEach((antigoId, vantagem) -> {
            for (VantagemEfeito original : ativos(efeitoRepository.findByVantagemConfigId(antigoId))) {
                AtributoConfig atributo = original.getAtributoAlvo() == null ? null : atributos.get(original.getAtributoAlvo().getId());
                AptidaoConfig aptidao = original.getAptidaoAlvo() == null ? null : aptidoes.get(original.getAptidaoAlvo().getId());
                BonusConfig derivado = original.getBonusAlvo() == null ? null : bonus.get(original.getBonusAlvo().getId());
                MembroCorpoConfig membro = original.getMembroAlvo() == null ? null : membros.get(original.getMembroAlvo().getId());
                if (perdeuAlvo(original.getAtributoAlvo(), atributo) || perdeuAlvo(original.getAptidaoAlvo(), aptidao)
                        || perdeuAlvo(original.getBonusAlvo(), derivado) || perdeuAlvo(original.getMembroAlvo(), membro)) {
                    continue;
                }
                efeitoRepository.save(VantagemEfeito.builder()
                        .vantagemConfig(vantagem)
                        .tipoEfeito(original.getTipoEfeito())
                        .atributoAlvo(atributo)
                        .aptidaoAlvo(aptidao)
                        .bonusAlvo(derivado)
                        .membroAlvo(membro)
                        .valorFixo(original.getValorFixo())
                        .valorPorNivel(original.getValorPorNivel())
                        .formula(original.getFormula())
                        .descricaoEfeito(original.getDescricaoEfeito())
                        .dadoNome(original.getDadoNome())
                        .dadoFaces(original.getDadoFaces())
                        .dadoReinicia(original.getDadoReinicia())
                        .build());
            }
        });
    }

    /** A origem apontava para um alvo que não foi copiado (excluído). */
    private boolean perdeuAlvo(Object alvoOriginal, Object alvoNovo) {
        return alvoOriginal != null && alvoNovo == null;
    }

    private void copiarPreRequisitos(Map<Long, VantagemConfig> vantagens, Map<Long, Raca> racas,
                                     Map<Long, ClassePersonagem> classes, Map<Long, AtributoConfig> atributos,
                                     Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus) {
        vantagens.forEach((antigoId, vantagem) -> {
            for (VantagemPreRequisito original : ativos(preRequisitoRepository.findByVantagemId(antigoId))) {
                VantagemConfig requisito = original.getRequisito() == null ? null : vantagens.get(original.getRequisito().getId());
                Raca raca = original.getRaca() == null ? null : racas.get(original.getRaca().getId());
                ClassePersonagem classe = original.getClasse() == null ? null : classes.get(original.getClasse().getId());
                AtributoConfig atributo = original.getAtributo() == null ? null : atributos.get(original.getAtributo().getId());
                AptidaoConfig aptidao = original.getAptidao() == null ? null : aptidoes.get(original.getAptidao().getId());
                BonusConfig derivado = original.getBonus() == null ? null : bonus.get(original.getBonus().getId());
                if (perdeuAlvo(original.getRequisito(), requisito) || perdeuAlvo(original.getRaca(), raca)
                        || perdeuAlvo(original.getClasse(), classe) || perdeuAlvo(original.getAtributo(), atributo)
                        || perdeuAlvo(original.getAptidao(), aptidao) || perdeuAlvo(original.getBonus(), derivado)) {
                    continue;
                }
                preRequisitoRepository.save(VantagemPreRequisito.builder()
                        .vantagem(vantagem)
                        .tipo(original.getTipo())
                        .requisito(requisito)
                        .nivelMinimo(original.getNivelMinimo())
                        .raca(raca)
                        .classe(classe)
                        .atributo(atributo)
                        .aptidao(aptidao)
                        .bonus(derivado)
                        .valorMinimo(original.getValorMinimo())
                        .build());
            }
        });
    }

    private void copiarRequisitosDeAptidao(Map<Long, VantagemConfig> vantagens, Map<Long, Raca> racas,
                                           Map<Long, ClassePersonagem> classes, Map<Long, AtributoConfig> atributos,
                                           Map<Long, AptidaoConfig> aptidoes) {
        aptidoes.forEach((antigoId, dona) -> {
            for (AptidaoRequisito original : ativos(aptidaoRequisitoRepository.findByAptidaoConfigId(antigoId))) {
                VantagemConfig requisito = original.getRequisito() == null ? null : vantagens.get(original.getRequisito().getId());
                Raca raca = original.getRaca() == null ? null : racas.get(original.getRaca().getId());
                ClassePersonagem classe = original.getClasse() == null ? null : classes.get(original.getClasse().getId());
                AtributoConfig atributo = original.getAtributo() == null ? null : atributos.get(original.getAtributo().getId());
                AptidaoConfig aptidao = original.getAptidao() == null ? null : aptidoes.get(original.getAptidao().getId());
                if (perdeuAlvo(original.getRequisito(), requisito) || perdeuAlvo(original.getRaca(), raca)
                        || perdeuAlvo(original.getClasse(), classe) || perdeuAlvo(original.getAtributo(), atributo)
                        || perdeuAlvo(original.getAptidao(), aptidao)) {
                    continue;
                }
                aptidaoRequisitoRepository.save(AptidaoRequisito.builder()
                        .aptidaoConfig(dona)
                        .grupo(original.getGrupo())
                        .tipo(original.getTipo())
                        .requisito(requisito)
                        .nivelMinimo(original.getNivelMinimo())
                        .raca(raca)
                        .classe(classe)
                        .atributo(atributo)
                        .aptidao(aptidao)
                        .valorMinimo(original.getValorMinimo())
                        .build());
            }
        });
    }

    private void copiarPontosVantagem(Long jogoOrigemId, Jogo novoJogo) {
        for (PontosVantagemConfig original : ativos(pontosVantagemRepository.findByJogoIdOrderByNivel(jogoOrigemId))) {
            pontosVantagemRepository.save(PontosVantagemConfig.builder()
                    .jogo(novoJogo)
                    .nivel(original.getNivel())
                    .pontosGanhos(original.getPontosGanhos())
                    .build());
        }
    }

    private void copiarSubRecursosDeClasse(Map<Long, ClassePersonagem> classes, Map<Long, BonusConfig> bonus,
                                           Map<Long, AptidaoConfig> aptidoes, Map<Long, VantagemConfig> vantagens) {
        classes.forEach((antigoId, classe) -> {
            for (ClasseBonus original : ativos(classeBonusRepository.findByClasseId(antigoId))) {
                BonusConfig alvo = bonus.get(original.getBonus().getId());
                if (alvo != null) {
                    classeBonusRepository.save(ClasseBonus.builder()
                            .classe(classe).bonus(alvo).valorPorNivel(original.getValorPorNivel()).build());
                }
            }
            for (ClasseAptidaoBonus original : ativos(classeAptidaoBonusRepository.findByClasseId(antigoId))) {
                AptidaoConfig alvo = aptidoes.get(original.getAptidao().getId());
                if (alvo != null) {
                    classeAptidaoBonusRepository.save(ClasseAptidaoBonus.builder()
                            .classe(classe).aptidao(alvo).bonus(original.getBonus()).build());
                }
            }
            for (ClassePontosConfig original : ativos(classePontosRepository.findByClassePersonagemIdOrderByNivel(antigoId))) {
                classePontosRepository.save(ClassePontosConfig.builder()
                        .classePersonagem(classe)
                        .nivel(original.getNivel())
                        .pontosAtributo(original.getPontosAtributo())
                        .pontosVantagem(original.getPontosVantagem())
                        .build());
            }
            for (ClasseVantagemPreDefinida original : ativos(classeVantagemRepository.findByClassePersonagemIdOrderByNivelAscIdAsc(antigoId))) {
                VantagemConfig alvo = vantagens.get(original.getVantagemConfig().getId());
                if (alvo != null) {
                    classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                            .classePersonagem(classe).nivel(original.getNivel()).vantagemConfig(alvo).build());
                }
            }
        });
    }

    private void copiarSubRecursosDeRaca(Map<Long, Raca> racas, Map<Long, AtributoConfig> atributos,
                                         Map<Long, ClassePersonagem> classes, Map<Long, VantagemConfig> vantagens) {
        racas.forEach((antigoId, raca) -> {
            for (RacaBonusAtributo original : ativos(racaBonusRepository.findByRacaId(antigoId))) {
                AtributoConfig alvo = atributos.get(original.getAtributo().getId());
                if (alvo != null) {
                    racaBonusRepository.save(RacaBonusAtributo.builder()
                            .raca(raca).atributo(alvo).bonus(original.getBonus()).build());
                }
            }
            for (RacaClassePermitida original : ativos(racaClasseRepository.findByRacaId(antigoId))) {
                ClassePersonagem alvo = classes.get(original.getClasse().getId());
                if (alvo != null) {
                    racaClasseRepository.save(RacaClassePermitida.builder().raca(raca).classe(alvo).build());
                }
            }
            for (RacaPontosConfig original : ativos(racaPontosRepository.findByRacaIdOrderByNivel(antigoId))) {
                racaPontosRepository.save(RacaPontosConfig.builder()
                        .raca(raca)
                        .nivel(original.getNivel())
                        .pontosAtributo(original.getPontosAtributo())
                        .pontosVantagem(original.getPontosVantagem())
                        .build());
            }
            for (RacaVantagemPreDefinida original : ativos(racaVantagemRepository.findByRacaIdOrderByNivelAscIdAsc(antigoId))) {
                VantagemConfig alvo = vantagens.get(original.getVantagemConfig().getId());
                if (alvo != null) {
                    racaVantagemRepository.save(RacaVantagemPreDefinida.builder()
                            .raca(raca).nivel(original.getNivel()).vantagemConfig(alvo).build());
                }
            }
        });
    }

    private Map<Long, RaridadeItemConfig> copiarRaridades(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), RaridadeItemConfig::getId, original -> raridadeRepository.save(RaridadeItemConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .cor(original.getCor())
                    .ordemExibicao(original.getOrdemExibicao())
                    .bonusAtributoMin(original.getBonusAtributoMin())
                    .bonusAtributoMax(original.getBonusAtributoMax())
                    .bonusDerivadoMin(original.getBonusDerivadoMin())
                    .bonusDerivadoMax(original.getBonusDerivadoMax())
                    .descricao(original.getDescricao())
                    .podeJogadorAdicionar(original.isPodeJogadorAdicionar())
                    .build()));
    }

    private Map<Long, TipoItemConfig> copiarTiposItem(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(tipoItemRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId), TipoItemConfig::getId, original -> tipoItemRepository.save(TipoItemConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .categoria(original.getCategoria())
                    .subcategoria(original.getSubcategoria())
                    .ordemExibicao(original.getOrdemExibicao())
                    .descricao(original.getDescricao())
                    .requerDuasMaos(original.isRequerDuasMaos())
                    .build()));
    }

    private Map<Long, ItemConfig> copiarItens(Long jogoOrigemId, Jogo novoJogo,
                                              Map<Long, RaridadeItemConfig> raridades,
                                              Map<Long, TipoItemConfig> tipos) {
        Map<Long, ItemConfig> copias = new LinkedHashMap<>();
        for (ItemConfig original : ativos(itemRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId))) {
            RaridadeItemConfig raridade = raridades.get(original.getRaridade().getId());
            TipoItemConfig tipo = tipos.get(original.getTipo().getId());
            if (raridade == null || tipo == null) {
                log.warn("Item '{}' ignorado: raridade ou tipo excluído.", original.getNome());
                continue;
            }
            copias.put(original.getId(), itemRepository.save(ItemConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .raridade(raridade)
                    .tipo(tipo)
                    .peso(original.getPeso())
                    .valor(original.getValor())
                    .duracaoPadrao(original.getDuracaoPadrao())
                    .nivelMinimo(original.getNivelMinimo())
                    .propriedades(original.getPropriedades())
                    .descricao(original.getDescricao())
                    .icone(original.getIcone())
                    .ordemExibicao(original.getOrdemExibicao())
                    .imagem(mesmaImagem(original.getImagem()))
                    .tags(new ArrayList<>(original.getTags()))
                    .build()));
        }
        return copias;
    }

    private void copiarKits(Long jogoOrigemId, Jogo novoJogo, Map<Long, ItemConfig> itens) {
        for (KitConfig original : kitRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId)) {
            KitConfig copia = KitConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .icone(original.getIcone())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build();
            PecasDoKit.comItem(original).stream()
                    .filter(peca -> itens.containsKey(peca.getItemConfig().getId()))
                    .forEach(peca -> copia.getPecas().add(KitItem.builder()
                            .kit(copia)
                            .itemConfig(itens.get(peca.getItemConfig().getId()))
                            .quantidade(peca.getQuantidade())
                            .ordem(peca.getOrdem())
                            .build()));
            if (!copia.getPecas().isEmpty()) {
                kitRepository.save(copia);
            }
        }
    }

    private void copiarEfeitosERequisitosDeItens(Map<Long, ItemConfig> itens, Map<Long, AtributoConfig> atributos,
                                                 Map<Long, AptidaoConfig> aptidoes, Map<Long, BonusConfig> bonus,
                                                 Map<Long, VantagemConfig> vantagens,
                                                 Map<Long, CondicaoConfig> condicoes,
                                                 Map<Long, HabilidadeConfig> habilidades) {
        itens.forEach((antigoId, item) -> {
            for (ItemEfeito original : itemEfeitoRepository.findByItemConfigId(antigoId)) {
                AtributoConfig atributo = original.getAtributoAlvo() == null ? null : atributos.get(original.getAtributoAlvo().getId());
                AptidaoConfig aptidao = original.getAptidaoAlvo() == null ? null : aptidoes.get(original.getAptidaoAlvo().getId());
                BonusConfig derivado = original.getBonusAlvo() == null ? null : bonus.get(original.getBonusAlvo().getId());
                if (perdeuAlvo(original.getAtributoAlvo(), atributo) || perdeuAlvo(original.getAptidaoAlvo(), aptidao)
                        || perdeuAlvo(original.getBonusAlvo(), derivado)) {
                    continue;
                }
                Dadiva dadiva = null;
                if (original.getTipoEfeito().daAlgo()) {
                    Dadiva antiga = original.dadivaOuVazia();
                    VantagemConfig vantagem = antiga.getVantagemAlvo() == null ? null
                            : vantagens.get(antiga.getVantagemAlvo().getId());
                    CondicaoConfig condicao = antiga.getCondicaoAlvo() == null ? null
                            : condicoes.get(antiga.getCondicaoAlvo().getId());
                    HabilidadeConfig habilidade = antiga.getHabilidadeAlvo() == null ? null
                            : habilidades.get(antiga.getHabilidadeAlvo().getId());
                    if (perdeuAlvo(antiga.getVantagemAlvo(), vantagem) || perdeuAlvo(antiga.getCondicaoAlvo(), condicao)
                            || perdeuAlvo(antiga.getHabilidadeAlvo(), habilidade)) {
                        continue;
                    }
                    dadiva = antiga.toBuilder().vantagemAlvo(vantagem).condicaoAlvo(condicao)
                            .habilidadeAlvo(habilidade).build();
                }
                itemEfeitoRepository.save(ItemEfeito.builder()
                        .itemConfig(item)
                        .tipoEfeito(original.getTipoEfeito())
                        .atributoAlvo(atributo)
                        .aptidaoAlvo(aptidao)
                        .bonusAlvo(derivado)
                        .valorFixo(original.getValorFixo())
                        .formula(original.getFormula())
                        .descricaoEfeito(original.getDescricaoEfeito())
                        .alvoFormula(original.getAlvoFormula())
                        .dadoNome(original.getDadoNome())
                        .dadoFaces(original.getDadoFaces())
                        .dadoQuantidade(original.getDadoQuantidade())
                        .dadiva(dadiva)
                        .build());
            }
            for (ItemRequisito original : itemRequisitoRepository.findByItemConfigId(antigoId)) {
                itemRequisitoRepository.save(ItemRequisito.builder()
                        .itemConfig(item)
                        .tipo(original.getTipo())
                        .alvo(original.getAlvo())
                        .valorMinimo(original.getValorMinimo())
                        .build());
            }
        });
    }

    private void copiarEquipamentoInicial(Map<Long, ClassePersonagem> classes, Map<Long, ItemConfig> itens) {
        classes.forEach((antigoId, classe) -> {
            for (ClasseEquipamentoInicial original : ativos(equipamentoRepository.findByClasseId(antigoId))) {
                ItemConfig item = itens.get(original.getItemConfig().getId());
                if (item != null) {
                    equipamentoRepository.save(ClasseEquipamentoInicial.builder()
                            .classe(classe)
                            .itemConfig(item)
                            .obrigatorio(original.isObrigatorio())
                            .grupoEscolha(original.getGrupoEscolha())
                            .quantidade(original.getQuantidade())
                            .build());
                }
            }
        });
    }

    private void copiarEquipamentoInicialDasRacas(Map<Long, Raca> racas, Map<Long, ItemConfig> itens) {
        racas.forEach((antigoId, raca) -> {
            for (RacaEquipamentoInicial original : ativos(racaEquipamentoRepository.findByRacaId(antigoId))) {
                ItemConfig item = itens.get(original.getItemConfig().getId());
                if (item != null) {
                    racaEquipamentoRepository.save(RacaEquipamentoInicial.builder()
                            .raca(raca)
                            .itemConfig(item)
                            .obrigatorio(original.isObrigatorio())
                            .grupoEscolha(original.getGrupoEscolha())
                            .quantidade(original.getQuantidade())
                            .build());
                }
            }
        });
    }

    private Map<Long, HabilidadeConfig> copiarHabilidades(Long jogoOrigemId, Jogo novoJogo,
                                                          Map<Long, ClassePersonagem> classes) {
        var originais = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId);
        var copias = copiar(originais, HabilidadeConfig::getId, original -> {
            List<Long> classeIds = original.getClasseIds().stream()
                    .map(classes::get)
                    .filter(Objects::nonNull)
                    .map(ClassePersonagem::getId)
                    .collect(Collectors.toCollection(ArrayList::new));
            // Sem nenhuma das classes, sai da progressão: senão seria oferecida a todos
            boolean perdeuTodas = classeIds.isEmpty() && !original.getClasseIds().isEmpty();
            return habilidadeRepository.save(HabilidadeConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .danoEfeito(original.getDanoEfeito())
                    .custoEssencia(original.getCustoEssencia())
                    .ordemExibicao(original.getOrdemExibicao())
                    .tags(new ArrayList<>(original.getTags()))
                    .badalares(new ArrayList<>(original.getBadalares()))
                    .classeIds(classeIds)
                    .nivelMinimo(perdeuTodas ? null : original.getNivelMinimo())
                    .build());
        });
        // Depois de todas existirem: a anterior pode vir adiante na ordem
        originais.stream().filter(o -> o.getEvoluiDe() != null && copias.containsKey(o.getId()))
                .forEach(o -> copias.get(o.getId()).setEvoluiDe(copias.get(o.getEvoluiDe().getId())));
        return copias;
    }

    private void copiarBadalares(Long jogoOrigemId, Jogo novoJogo) {
        for (BadalarConfig original : badalarRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId)) {
            badalarRepository.save(BadalarConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .tipo(original.getTipo())
                    .custoAtivacao(original.getCustoAtivacao())
                    .custoTurno(original.getCustoTurno())
                    .bonusUsados(original.getBonusUsados())
                    .bonusConcedido(original.getBonusConcedido())
                    .efeitoEscala(original.getEfeitoEscala())
                    .contramedida(original.getContramedida())
                    .treino(original.getTreino())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build());
        }
    }

    private void copiarDificuldadesNpc(Long jogoOrigemId, Jogo novoJogo, Map<Long, AtributoConfig> atributos) {
        for (NpcDificuldadeConfig original : ativos(npcRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId))) {
            NpcDificuldadeConfig copia = NpcDificuldadeConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .foco(original.getFoco())
                    .ordemExibicao(original.getOrdemExibicao())
                    .percentual(original.getPercentual())
                    .build();
            for (NpcDificuldadeAtributo valor : ativos(original.getValoresAtributo())) {
                AtributoConfig atributo = atributos.get(valor.getAtributoConfig().getId());
                if (atributo != null) {
                    copia.getValoresAtributo().add(NpcDificuldadeAtributo.builder()
                            .npcDificuldadeConfig(copia)
                            .atributoConfig(atributo)
                            .valorBase(valor.getValorBase())
                            .build());
                }
            }
            npcRepository.save(copia);
        }
    }

    private void copiarModelosDeCompanheiro(Long jogoOrigemId, Jogo novoJogo, Map<Long, AtributoConfig> atributos) {
        for (CompanheiroModeloConfig original : ativos(
                companheiroModeloRepository.findByJogoIdOrderByOrdemExibicao(jogoOrigemId))) {
            CompanheiroModeloConfig copia = CompanheiroModeloConfig.builder()
                    .jogo(novoJogo)
                    .nome(original.getNome())
                    .descricao(original.getDescricao())
                    .ordemExibicao(original.getOrdemExibicao())
                    .build();
            for (CompanheiroModeloAtributo valor : ativos(original.getValoresAtributo())) {
                AtributoConfig atributo = atributos.get(valor.getAtributoConfig().getId());
                if (atributo != null) {
                    copia.getValoresAtributo().add(CompanheiroModeloAtributo.builder()
                            .companheiroModeloConfig(copia)
                            .atributoConfig(atributo)
                            .valorBase(valor.getValorBase())
                            .porNivel(valor.getPorNivel())
                            .build());
                }
            }
            companheiroModeloRepository.save(copia);
        }
    }

    private Map<Long, MoedaConfig> copiarMoedas(Long jogoOrigemId, Jogo novoJogo) {
        return copiar(moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoOrigemId), MoedaConfig::getId,
                original -> moedaRepository.save(MoedaConfig.builder()
                        .jogo(novoJogo)
                        .nome(original.getNome())
                        .cor(original.getCor())
                        .ordemExibicao(original.getOrdemExibicao())
                        .relacao(original.getRelacao())
                        .valorBase(original.getValorBase())
                        .precoCatalogo(original.isPrecoCatalogo())
                        .build()));
    }

    private void copiarDinheiroInicial(Map<Long, ClassePersonagem> classes, Map<Long, Raca> racas,
                                       Map<Long, MoedaConfig> moedas, Jogo novoJogo) {
        classes.forEach((antigoId, classe) -> copiarDinheiro(
                dinheiroRepository.findByClasseId(antigoId), moedas, novoJogo, classe.getId(), null));
        racas.forEach((antigoId, raca) -> copiarDinheiro(
                dinheiroRepository.findByRacaId(antigoId), moedas, novoJogo, null, raca.getId()));
    }

    private void copiarDinheiro(List<DinheiroInicial> originais, Map<Long, MoedaConfig> moedas, Jogo novoJogo,
                                Long classeId, Long racaId) {
        for (DinheiroInicial original : originais) {
            MoedaConfig moeda = moedas.get(original.getMoedaId());
            if (moeda != null) {
                dinheiroRepository.save(DinheiroInicial.builder()
                        .jogoId(novoJogo.getId()).classeId(classeId).racaId(racaId)
                        .moedaId(moeda.getId()).quantidade(original.getQuantidade()).build());
            }
        }
    }

    /** Objeto novo com as mesmas chaves: a cópia usa o mesmo arquivo. */
    private static ImagemDoCadastro mesmaImagem(ImagemDoCadastro original) {
        return original == null ? null : new ImagemDoCadastro(original.getChave(), original.getChaveMiniatura());
    }

    private Usuario getUsuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        String email = authentication.getName();
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
