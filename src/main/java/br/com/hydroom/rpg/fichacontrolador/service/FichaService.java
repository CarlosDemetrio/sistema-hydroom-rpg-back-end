package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.HashMap;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RequisitoDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AptidaoRequisitoService;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest.AtributoDoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoLancamentoXp;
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

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;

/**
 * Service para gerenciamento de Fichas de personagem.
 *
 * <p>Responsabilidades:</p>
 * <ul>
 *   <li>CRUD de fichas</li>
 *   <li>Inicialização automática de sub-registros ao criar ficha</li>
 *   <li>Controle de acesso: Mestre vê tudo, Jogador vê apenas as próprias fichas</li>
 * </ul>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaService {

    // Repositories de ficha
    private static final int MAXIMO_DE_FAVORITAS = 4;

    private final ItensQueDao itensQueDao;
    private final FichaRepository fichaRepository;
    private final FichaTituloService fichaTituloService;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaBonusRepository fichaBonusRepository;
    private final FichaVidaRepository fichaVidaRepository;
    private final FichaVidaMembroRepository fichaVidaMembroRepository;
    private final FichaEssenciaRepository fichaEssenciaRepository;
    private final FichaAmeacaRepository fichaAmeacaRepository;
    private final FichaProspeccaoRepository fichaProspeccaoRepository;
    private final FichaRenascimentoRepository renascimentoRepository;
    private final FichaDescricaoFisicaRepository fichaDescricaoFisicaRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaVisibilidadeRepository fichaVisibilidadeRepository;
    private final FichaItemRepository fichaItemRepository;
    private final FichaHabilidadeRepository fichaHabilidadeRepository;
    private final FichaItemEfeitoRepository fichaItemEfeitoRepository;
    private final br.com.hydroom.rpg.fichacontrolador.repository.FichaItemDadivaRepository fichaItemDadivaRepository;

    // Repositories de configuração
    private final ConfiguracaoAtributoRepository atributoConfigRepository;
    private final ConfiguracaoAptidaoRepository aptidaoConfigRepository;
    private final BonusConfigRepository bonusConfigRepository;
    private final MembroCorpoConfigRepository membroCorpoConfigRepository;
    private final DadoProspeccaoConfigRepository dadoProspeccaoConfigRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final GeneroConfigRepository generoConfigRepository;
    private final IndoleConfigRepository indoleConfigRepository;
    private final PresencaConfigRepository presencaConfigRepository;
    private final ClasseBonusRepository classeBonusRepository;
    private final ClasseAptidaoBonusRepository classeAptidaoBonusRepository;
    private final RacaBonusAtributoRepository racaBonusAtributoRepository;

    // Repositories de configuração de nível
    private final XpDoNivel xpDoNivel;

    // Outros
    private final JogoRepository jogoRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;

    // Services de cálculo e validação
    private final FichaCalculationService fichaCalculationService;
    private final PartesDoJogoService partesDoJogoService;
    private final AptidaoRequisitoService aptidaoRequisitoService;
    private final AvaliadorRequisitos avaliadorRequisitos;
    private final EfeitosTemporariosService efeitosTemporariosService;
    private final CargaService cargaService;
    private final FichaAjusteRepository fichaAjusteRepository;
    private final FichaValidationService fichaValidationService;
    private final FichaResumoService fichaResumoService;
    private final VantagemAutoConcessaoService vantagemAutoConcessaoService;
    private final HabilidadeProgressaoService habilidadeProgressaoService;
    private final PontosFichaService pontosFichaService;
    private final KitInicialService kitInicialService;
    private final CarteiraLancamentos carteiraLancamentos;
    private final XpLancamentos xpLancamentos;
    private final RecuperacaoDoNivel recuperacaoDoNivel;
    private final CompanheirosService companheirosService;
    private final Eventos eventos;
    private final jakarta.persistence.EntityManager entityManager;

    /**
     * Cria uma nova ficha e inicializa todos os sub-registros automaticamente.
     */
    @Transactional
    public Ficha criar(CreateFichaRequest request) {
        Long jogoId = request.jogoId();

        // 1. Buscar jogo
        Jogo jogo = jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        // 2. Verificar acesso do usuário
        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (!isMestre) {
            // Jogador: verificar participação aprovada
            boolean isAprovado = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
                    jogoId, usuarioAtual.getId(), br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.APROVADO);
            if (!isAprovado) {
                throw new ForbiddenException("Acesso negado: você não é participante aprovado deste jogo.");
            }
        }

        // 3. Jogador não pode criar NPC
        if (!isMestre && Boolean.TRUE.equals(request.isNpc())) {
            throw new ForbiddenException("Apenas o Mestre pode criar NPCs.");
        }

        // 4. Determinar jogadorId
        Long jogadorId = request.jogadorId();
        if (!isMestre) {
            // Jogador só pode criar ficha para si mesmo
            jogadorId = usuarioAtual.getId();
        } else if (jogadorId != null && !Boolean.TRUE.equals(request.isNpc())
                && !jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
                        jogoId, jogadorId, br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante.APROVADO)) {
            throw new ValidationException("Jogador " + jogadorId + " não é participante aprovado do jogo.");
        }

        // 5. Validar FK do mesmo jogo (se fornecidos)
        Raca raca = null;
        if (request.racaId() != null) {
            raca = racaRepository.findById(request.racaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Raça não encontrada: " + request.racaId()));
            if (!raca.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Raça não pertence a este jogo.");
            }
        }

        ClassePersonagem classe = null;
        if (request.classeId() != null) {
            classe = classeRepository.findById(request.classeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Classe não encontrada: " + request.classeId()));
            if (!classe.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Classe não pertence a este jogo.");
            }
            recusarInsolita(classe, isMestre);
        }

        GeneroConfig genero = null;
        if (request.generoId() != null) {
            genero = generoConfigRepository.findById(request.generoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Gênero não encontrado: " + request.generoId()));
            if (!genero.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Gênero não pertence a este jogo.");
            }
        }

        IndoleConfig indole = null;
        if (request.indoleId() != null) {
            indole = indoleConfigRepository.findById(request.indoleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Índole não encontrada: " + request.indoleId()));
            if (!indole.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Índole não pertence a este jogo.");
            }
        }

        PresencaConfig presenca = null;
        if (request.presencaId() != null) {
            presenca = presencaConfigRepository.findById(request.presencaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Presença não encontrada: " + request.presencaId()));
            if (!presenca.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Presença não pertence a este jogo.");
            }
        }

        // 5.1. Validar combinacao raca + classe (se ambos fornecidos)
        if (raca != null && classe != null) {
            Ficha fichaTemp = Ficha.builder().raca(raca).classe(classe).build();
            fichaValidationService.validarClassePermitidaPorRaca(fichaTemp);
            fichaValidationService.validarRacaAceitaPelaClasse(fichaTemp);
        }

        // 6. Criar e salvar a Ficha
        boolean isNpc = Boolean.TRUE.equals(request.isNpc());
        Ficha ficha = Ficha.builder()
                .jogo(jogo)
                .nome(request.nome())
                .jogadorId(isNpc ? null : jogadorId)
                .raca(raca)
                .classe(classe)
                .genero(genero)
                .indole(indole)
                .presenca(presenca)
                .isNpc(isNpc)
                .semLimiteDePontos(isNpc ? Boolean.TRUE.equals(request.semLimiteDePontos()) : null)
                .build();

        ficha = fichaRepository.save(ficha);

        // 7. Inicializar sub-registros
        completarSubRegistros(ficha);

        // 8. Auto-conceder vantagens pré-definidas para nível 1 (classe + raça)
        List<FichaVantagem> autoVantagens =
                vantagemAutoConcessaoService.concederVantagensParaNivel(ficha, 1);
        habilidadeProgressaoService.aoAlcancar(ficha, 0, Objects.requireNonNullElse(ficha.getNivel(), 1));

        kitInicialService.reconciliar(ficha);

        // 9. Recalcular valores derivados (inclui efeitos de vantagens auto-concedidas)
        recalcular(ficha);

        if (!autoVantagens.isEmpty()) {
            log.info("Ficha '{}' (ID: {}): {} vantagem(ns) auto-concedida(s) no nivel 1",
                    ficha.getNome(), ficha.getId(), autoVantagens.size());
        }

        log.info("Ficha '{}' criada com sucesso (ID: {})", ficha.getNome(), ficha.getId());
        eventos.fichas(ficha, "criou uma ficha");
        return ficha;
    }

    /**
     * Cria um companheiro pronto para jogar, ligado a um personagem ou NPC: mesmo jogador, mesmo
     * nível e XP. Sem raça, classe, kit nem vantagens de nível.
     */
    @Transactional
    public Ficha criarCompanheiro(Long donoId, CriarCompanheiroRequest request) {
        Ficha dono = fichaRepository.findByIdParaAlterar(donoId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + donoId));
        verificarAcessoMestreDoJogo(dono, "criar companheiros");
        if (dono.ehCompanheiro()) {
            throw new BusinessException("Um companheiro não pode ter companheiro.");
        }
        if (dono.getStatus() != FichaStatus.ATIVA && dono.getStatus() != FichaStatus.COMPLETA) {
            throw new BusinessException("Só um personagem em jogo recebe companheiro.");
        }

        partesDoJogoService.exigir(dono.getJogo().getId(), ParteDoJogo.COMPANHEIROS);
        exigirVagaDeCompanheiro(dono);

        CompanheiroModeloConfig modelo = request.modeloId() == null ? null
                : companheirosService.modeloDoJogo(request.modeloId(), dono.getJogo().getId());
        String tipo = request.tipo() == null || request.tipo().isBlank() ? modelo.getNome() : request.tipo();

        Ficha ficha = fichaRepository.save(Ficha.builder()
                .jogo(dono.getJogo())
                .nome(request.nome())
                .descricao(request.descricao())
                .jogadorId(dono.getJogadorId())
                .isNpc(dono.isNpc())
                .nivel(dono.getNivel())
                .xp(dono.getXp())
                .donoFichaId(donoId)
                .semLimiteDePontos(false)
                .tipoCompanheiro(tipo)
                .modeloCompanheiroId(request.modeloId())
                .kitFechado(true)
                .build());
        completarSubRegistros(ficha);

        if (modelo != null) {
            companheirosService.aplicarModelo(ficha, modelo);
        }
        // O atributo enviado vale no lugar do modelo
        Long fichaId = ficha.getId();
        for (AtributoDoCompanheiro pedido : Objects.requireNonNullElse(
                request.atributos(), List.<AtributoDoCompanheiro>of())) {
            fichaAtributoRepository.findByFichaIdAndAtributoConfigId(fichaId, pedido.atributoConfigId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Este atributo não existe nesta ficha: " + pedido.atributoConfigId()))
                    .setBase(pedido.base());
        }

        // Ainda em rascunho na conta: assim ele nasce com a vida e a essência cheias
        recalcular(ficha);
        ficha.setStatus(FichaStatus.ATIVA);

        eventos.fichas(ficha, "criou um companheiro");
        return ficha;
    }

    /** Com o dono travado, senão dois pedidos juntos passam do limite. */
    private void exigirVagaDeCompanheiro(Ficha dono) {
        Integer limite = partesDoJogoService.doJogo(dono.getJogo().getId()).limiteCompanheiros();
        if (limite != null && fichaRepository.countByDonoFichaIdAndStatusNotIn(
                dono.getId(), List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA)) >= limite) {
            throw new BusinessException("Este personagem já tem o máximo de companheiros (" + limite + ").");
        }
    }

    /** Mestre vê todos; jogador, só os dos personagens dele; quem não participa, nenhum. */
    public List<Ficha> listarCompanheiros(Long jogoId, Long donoId) {
        jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        if (!partesDoJogoService.ligada(jogoId, ParteDoJogo.COMPANHEIROS)) {
            return List.of();
        }

        Usuario usuarioAtual = getUsuarioAtual();
        if (jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            return fichaRepository.findCompanheiros(jogoId, donoId, null);
        }
        if (!authorizationService.participaDoJogo(jogoId, usuarioAtual.getId())) {
            return List.of();
        }
        return fichaRepository.findCompanheiros(jogoId, donoId, usuarioAtual.getId());
    }

    /** Nome de cada dono, numa consulta só. Dono excluído não entra. */
    public Map<Long, String> nomesDasFichas(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return fichaRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Ficha::getId, Ficha::getNome));
    }

    /**
     * Busca uma ficha por ID, verificando acesso.
     * Usa JOIN FETCH para carregar relacionamentos ManyToOne e evitar N+1 no mapper.
     */
    public Ficha buscarPorId(Long id) {
        Ficha ficha = fichaRepository.findByIdWithRelationships(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + id));

        if (!soVeNomeEImagem(ficha)) {
            verificarAcessoLeitura(ficha);
        }
        return ficha;
    }

    /**
     * NPC visível a todos ou liberado a quem pede: o Jogador que participa do jogo o abre, mas a
     * resposta leva só o nome e a imagem. O ADMIN com liberação segue vendo a ficha.
     */
    public boolean soVeNomeEImagem(Ficha ficha) {
        if (!ficha.isNpc()) {
            return false;
        }
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();
        if (jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            return false;
        }
        boolean liberado = fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(ficha.getId(), usuarioAtual.getId());
        return (ficha.isVisivelGlobalmente() || liberado)
                && !(liberado && authorizationService.isAdmin())
                && authorizationService.participaDoJogo(jogoId, usuarioAtual.getId());
    }

    /**
     * Lista fichas de um jogo.
     * Mestre vê todas (incluindo NPCs); Jogador vê apenas as suas.
     */
    public List<Ficha> listar(Long jogoId) {
        jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return fichaRepository.findByJogoId(jogoId);
        } else if (!authorizationService.participaDoJogo(jogoId, usuarioAtual.getId())) {
            return List.of();
        } else {
            return fichaRepository.findByJogoIdAndJogadorId(jogoId, usuarioAtual.getId());
        }
    }

    /**
     * Lista fichas de um jogo com filtros opcionais.
     * Mestre vê todas (isNpc=false); Jogador vê as suas, os NPCs visíveis para todos e os liberados para ele.
     * Usa JOIN FETCH para carregar relacionamentos ManyToOne e evitar N+1 no mapper.
     */
    public List<Ficha> listarComFiltros(Long jogoId, String nome, Long classeId, Long racaId, Integer nivel) {
        jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        String nomeNormalizado = normalizarFiltroNome(nome);

        if (isMestre) {
            if (nomeNormalizado == null) {
                return fichaRepository.findByJogoIdWithFiltersAndRelationships(jogoId, classeId, racaId, nivel);
            }
            return fichaRepository.findByJogoIdWithNomeFilterAndRelationships(
                    jogoId, nomeNormalizado, classeId, racaId, nivel);
        } else if (!authorizationService.participaDoJogo(jogoId, usuarioAtual.getId())) {
            return List.of();
        } else {
            // Fichas próprias do jogador
            List<Ficha> fichasJogador;
            if (nomeNormalizado == null) {
                fichasJogador = fichaRepository.findByJogoIdAndJogadorIdWithFiltersAndRelationships(
                        jogoId, usuarioAtual.getId(), classeId, racaId, nivel);
            } else {
                fichasJogador = fichaRepository.findByJogoIdAndJogadorIdWithNomeFilterAndRelationships(
                        jogoId, usuarioAtual.getId(), nomeNormalizado, classeId, racaId, nivel);
            }
            // NPCs revelados a todos ou liberados para este jogador
            List<Ficha> npcsVisiveis = fichaRepository.findNpcsDoJogador(jogoId, usuarioAtual.getId());

            List<Ficha> resultado = new java.util.ArrayList<>(fichasJogador);
            resultado.addAll(npcsVisiveis);
            return resultado;
        }
    }

    /**
     * Lista fichas do usuário atual em um jogo (apenas jogador, isNpc=false).
     * Usa JOIN FETCH para carregar relacionamentos ManyToOne e evitar N+1 no mapper.
     */
    public List<Ficha> listarMinhas(Long jogoId) {
        jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        Usuario usuarioAtual = getUsuarioAtual();
        if (!authorizationService.participaDoJogo(jogoId, usuarioAtual.getId())) {
            return List.of();
        }
        return fichaRepository.findByJogoIdAndJogadorIdAndIsNpcFalseWithRelationships(jogoId, usuarioAtual.getId());
    }

    /**
     * Lista apenas NPCs de um jogo (apenas Mestre).
     * Usa JOIN FETCH para carregar relacionamentos ManyToOne e evitar N+1 no mapper.
     */
    public List<Ficha> listarNpcs(Long jogoId) {
        jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre pode visualizar NPCs.");
        }

        return fichaRepository.findByJogoIdAndIsNpcTrueWithRelationships(jogoId);
    }

    /**
     * Atualiza dados básicos de uma ficha.
     */
    @Transactional
    public Ficha atualizar(Long id, UpdateFichaRequest request) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + id));

        FichaVidaService.exigirAbertaParaJogador(ficha, verificarAcessoEscrita(ficha));
        verificarValoresDoMestre(ficha, request);
        // A tela manda a ficha inteira: o mesmo XP de volta passa
        if (request.xp() != null
                && request.xp() != Objects.requireNonNullElse(ficha.getXp(), 0L).longValue()) {
            companheirosService.exigirXpProprio(ficha);
        }
        if (ficha.ehCompanheiro()) {
            aplicarRegrasDeCompanheiro(ficha, request);
        }
        LimiteDaFicha.XP.conferir(request.xp(), ficha.getXp());
        LimiteDaFicha.RENASCIMENTOS.conferir(request.renascimentos(), ficha.getRenascimentos());
        limparReferenciasExcluidas(ficha);

        Long jogoId = ficha.getJogo().getId();
        Long racaAnterior = ficha.getRaca() != null ? ficha.getRaca().getId() : null;
        Long classeAnterior = ficha.getClasse() != null ? ficha.getClasse().getId() : null;

        // O saldo só é cobrado na troca de raça ou classe fora do rascunho, medido antes da mudança
        // para quem já devia pontos. Renomear ou baixar o XP salva; no rascunho quem cobra é o concluir
        boolean cobraSaldo = ficha.getStatus() != FichaStatus.RASCUNHO
                && (request.racaId() != null && !request.racaId().equals(racaAnterior)
                || request.classeId() != null && !request.classeId().equals(classeAnterior));
        int dividaAtributo = cobraSaldo ? dividaDeAtributo(ficha) : Integer.MAX_VALUE;
        int dividaAptidao = cobraSaldo ? dividaDeAptidao(ficha) : Integer.MAX_VALUE;

        // Atualizar campos simples
        if (request.nome() != null) {
            ficha.setNome(request.nome());
        }
        long xpAnterior = Objects.requireNonNullElse(ficha.getXp(), 0L);
        int nivelAnterior = Objects.requireNonNullElse(ficha.getNivel(), 1);
        // Antes do XP: o que cada nível pede depende deles
        if (request.renascimentos() != null) {
            ficha.setRenascimentos(request.renascimentos());
        }
        if (request.xp() != null) {
            ficha.setXp(request.xp());
            // Auto-nível pelo XP. Nível 0 ou nenhum: mantém o atual (não rebaixa abaixo de 1)
            xpDoNivel.aoMudar(ficha, xpAnterior, request.xp(), nivelAnterior)
                    .filter(n -> n >= 1).ifPresent(ficha::setNivel);
        }

        if (request.descricao() != null) {
            ficha.setDescricao(request.descricao());
        }
        if (request.semLimiteDePontos() != null && (ficha.isNpc() || ficha.ehCompanheiro())) {
            verificarAcessoMestreDoJogo(ficha, "mudar o limite de pontos");
            ficha.setSemLimiteDePontos(request.semLimiteDePontos());
        }

        // Atualizar FKs com validação de jogo
        if (request.racaId() != null) {
            Raca raca = racaRepository.findById(request.racaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Raça não encontrada: " + request.racaId()));
            if (!raca.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Raça não pertence a este jogo.");
            }
            ficha.setRaca(raca);
        }

        if (request.classeId() != null) {
            ClassePersonagem classe = classeRepository.findById(request.classeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Classe não encontrada: " + request.classeId()));
            if (!classe.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Classe não pertence a este jogo.");
            }
            boolean trocouDeClasse = ficha.getClasse() == null || !ficha.getClasse().getId().equals(classe.getId());
            if (trocouDeClasse) {
                recusarInsolita(classe, authorizationService.isMestreNoJogo(jogoId));
            }
            ficha.setClasse(classe);
            if (trocouDeClasse) {
                // O bônus de aptidão é da classe: sai o da antiga e o recálculo aplica o da nova.
                // Fora da troca o campo fica, porque o Mestre também o digita.
                fichaAptidaoRepository.findByFichaId(id).forEach(a -> a.setClasse(0));
            }
        }

        if (request.generoId() != null) {
            GeneroConfig genero = generoConfigRepository.findById(request.generoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Gênero não encontrado: " + request.generoId()));
            if (!genero.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Gênero não pertence a este jogo.");
            }
            ficha.setGenero(genero);
        }

        if (request.indoleId() != null) {
            IndoleConfig indole = indoleConfigRepository.findById(request.indoleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Índole não encontrada: " + request.indoleId()));
            if (!indole.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Índole não pertence a este jogo.");
            }
            ficha.setIndole(indole);
        }

        if (request.presencaId() != null) {
            PresencaConfig presenca = presencaConfigRepository.findById(request.presencaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Presença não encontrada: " + request.presencaId()));
            if (!presenca.getJogo().getId().equals(jogoId)) {
                throw new ForbiddenException("Presença não pertence a este jogo.");
            }
            ficha.setPresenca(presenca);
        }

        if (!Objects.equals(racaAnterior, ficha.getRaca() != null ? ficha.getRaca().getId() : null)
                || !Objects.equals(classeAnterior, ficha.getClasse() != null ? ficha.getClasse().getId() : null)) {
            fichaValidationService.validarRacaAceitaPelaClasse(ficha);
        }

        // A exceção de aparência vale para a raça em que o Mestre a deu
        if (!Objects.equals(racaAnterior, ficha.getRaca() != null ? ficha.getRaca().getId() : null)) {
            fichaDescricaoFisicaRepository.findByFichaId(id)
                    .filter(d -> Boolean.TRUE.equals(d.getForaDaRacaLiberado()))
                    .ifPresent(d -> d.setForaDaRacaLiberado(false));
        }

        Ficha fichaAtualizada = fichaRepository.save(ficha);

        boolean trocouDePerfil = !Objects.equals(racaAnterior,
                        fichaAtualizada.getRaca() != null ? fichaAtualizada.getRaca().getId() : null)
                || !Objects.equals(classeAnterior,
                        fichaAtualizada.getClasse() != null ? fichaAtualizada.getClasse().getId() : null);
        if (trocouDePerfil && fichaAtualizada.getStatus() == FichaStatus.RASCUNHO) {
            vantagemAutoConcessaoService.trocarPreDefinidas(fichaAtualizada);
            // No rascunho saem as iniciais intocadas da classe anterior; a nova entrega as dela
            if (!Objects.equals(classeAnterior,
                    fichaAtualizada.getClasse() != null ? fichaAtualizada.getClasse().getId() : null)) {
                habilidadeProgressaoService.tirarIniciaisDeOutraClasse(fichaAtualizada, classeAnterior);
                habilidadeProgressaoService.aoAlcancar(fichaAtualizada, 0,
                        Objects.requireNonNullElse(fichaAtualizada.getNivel(), 1));
            }
        }

        kitInicialService.reconciliar(fichaAtualizada);

        if (request.xp() != null && request.xp() != xpAnterior) {
            xpLancamentos.registrar(fichaAtualizada, TipoLancamentoXp.EDICAO, request.xp() - xpAnterior,
                    nivelAnterior, null, null);
        }

        // Validar e recalcular após salvar campos básicos
        companheirosService.crescer(fichaAtualizada, nivelAnterior);
        validarERecalcular(fichaAtualizada, dividaAtributo, dividaAptidao);
        // A tela manda a ficha inteira: o mesmo XP de volta não é passagem de nível
        if (request.xp() != null && request.xp() != xpAnterior) {
            recuperacaoDoNivel.aposMudarDeNivel(fichaAtualizada, nivelAnterior);
        }

        eventos.ficha(fichaAtualizada, Parte.FICHA, "mudou a ficha");
        if (request.xp() != null) {
            companheirosService.acompanharDono(fichaAtualizada);
        }
        return fichaAtualizada;
    }

    /**
     * Soft delete de uma ficha (apenas Mestre).
     */
    @Transactional
    public void deletar(Long id) {
        Ficha ficha = fichaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + id));

        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre pode deletar fichas.");
        }

        eventos.fichas(ficha, "excluiu uma ficha");
        ficha.delete();
        fichaRepository.save(ficha);
        log.info("Ficha '{}' (ID: {}) deletada por {}", ficha.getNome(), ficha.getId(), usuarioAtual.getId());
    }

    /**
     * Duplica uma ficha existente com um novo nome.
     * Mestre pode duplicar qualquer ficha; Jogador só pode duplicar as próprias.
     * Copia todos os sub-registros com os mesmos valores da ficha original.
     */
    @Transactional
    public Ficha duplicar(Long fichaId, String novoNome, boolean manterJogador) {
        // Companheiro: o dono é travado antes, como em excluirNpc, para a cópia não nascer órfã
        Long donoId = fichaRepository.findDonoFichaId(fichaId).orElse(null);
        Optional<Ficha> dono = Optional.ofNullable(donoId).flatMap(fichaRepository::findByIdParaAlterar);
        boolean donoExcluido = donoId != null && dono.isEmpty();

        // Com trava: a cópia não pega a ficha no meio de uma troca de classe ou de um gasto
        Ficha original = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        if (original.ehCompanheiro()) {
            // Se já estava carregada, a trava não a atualiza
            entityManager.refresh(original);
        }

        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = original.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        // Jogador não pode duplicar fichas de NPC
        if (!isMestre && original.isNpc()) {
            throw new ForbiddenException("Acesso negado: Jogadores não podem duplicar fichas de NPC.");
        }

        if (!isMestre && !usuarioAtual.getId().equals(original.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para duplicar esta ficha.");
        }

        if (!isMestre && original.ehCompanheiro()) {
            throw new ForbiddenException("Só o Mestre duplica um companheiro.");
        }
        if (donoExcluido) {
            throw new BusinessException("O dono deste companheiro foi excluído.");
        }
        if (original.ehCompanheiro()) {
            partesDoJogoService.exigir(jogoId, ParteDoJogo.COMPANHEIROS);
            exigirVagaDeCompanheiro(dono.orElseThrow());
        }

        // A cópia de companheiro segue sempre com o jogador do dono
        Long jogadorId = manterJogador || original.ehCompanheiro() ? original.getJogadorId() : null;
        if (!isMestre) {
            authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
            // Jogador duplica para si mesmo
            jogadorId = usuarioAtual.getId();
        }

        boolean kitFechado = Boolean.TRUE.equals(original.getKitFechado())
                || original.getStatus() != FichaStatus.RASCUNHO;

        Ficha copia = Ficha.builder()
                .jogo(original.getJogo())
                .nome(novoNome)
                .tags(new ArrayList<>(original.getTags()))
                .jogadorId(original.isNpc() ? null : jogadorId)
                .raca(original.getRaca())
                .classe(original.getClasse())
                .genero(original.getGenero())
                .indole(original.getIndole())
                .presenca(original.getPresenca())
                .nivel(original.getNivel())
                .xp(original.getXp())
                .renascimentos(original.getRenascimentos())
                .ascensoes(original.getAscensoes())
                .pontosAtributoGuardados(original.getPontosAtributoGuardados())
                .pontosAptidaoGuardados(original.getPontosAptidaoGuardados())
                .pontosVantagemGuardados(original.getPontosVantagemGuardados())
                .numeroSorte(original.getNumeroSorte())
                .isNpc(original.isNpc())
                .descricao(original.getDescricao())
                .kitPulado(original.getKitPulado())
                .kitFechado(kitFechado)
                .donoFichaId(original.getDonoFichaId())
                .semLimiteDePontos(original.getSemLimiteDePontos())
                .tipoCompanheiro(original.getTipoCompanheiro())
                .modeloCompanheiroId(original.getModeloCompanheiroId())
                .build();

        copia = fichaRepository.save(copia);
        log.info("Duplicando ficha '{}' (ID: {}) como '{}' (ID: {})", original.getNome(), fichaId, novoNome, copia.getId());

        copiarSubRegistros(fichaId, copia, isMestre);
        carteiraLancamentos.copiar(fichaId, copia.getId());
        fichaTituloService.copiar(original, copia);
        copiarInforme(fichaId, copia);
        // Morto ou abandonado só volta pela cópia: ela nasce com o XP e o nível que o dono tem agora
        if (copia.ehCompanheiro()) {
            int nivelAnterior = Objects.requireNonNullElse(copia.getNivel(), 1);
            companheirosService.copiarDoDono(copia, dono.orElseThrow());
            companheirosService.crescer(copia, nivelAnterior);
        }
        recalcular(copia);
        if (copia.ehCompanheiro()) {
            // Só depois da conta: no rascunho a vida atual acompanha o total
            copia.setStatus(FichaStatus.ATIVA);
        }

        eventos.fichas(copia, "duplicou uma ficha");
        return copia;
    }

    /**
     * Atualiza a descrição textual de uma ficha (útil para NPCs).
     */
    @Transactional
    public Ficha atualizarDescricao(Long fichaId, String descricao) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        verificarAcessoEscrita(ficha);
        ficha.setDescricao(descricao);
        eventos.ficha(ficha, Parte.FICHA, "mudou a descrição");
        return fichaRepository.save(ficha);
    }

    /** O número da sorte pode ser trocado a qualquer hora; nulo tira. */
    @Transactional
    public void definirNumeroSorte(Long fichaId, Integer numero) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        boolean mestre = verificarAcessoEscrita(ficha);
        FichaVidaService.exigirAbertaParaJogador(ficha, mestre);
        Long jogoId = ficha.getJogo().getId();
        partesDoJogoService.exigir(jogoId, ParteDoJogo.DADO_TESTE);
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        int faces = partes.dadoTeste();
        if (numero != null && (numero < 1 || numero > faces)) {
            throw new BusinessException("Escolha um número de 1 a " + faces + ".");
        }
        if (Objects.equals(numero, ficha.getNumeroSorte())) {
            return;
        }
        if (partes.numeroSorteTravado() && !mestre && ficha.getStatus() != FichaStatus.RASCUNHO
                && ficha.getNumeroSorte() != null) {
            throw new BusinessException("Neste jogo, só o Mestre muda o número da sorte depois de escolhido.");
        }
        ficha.setNumeroSorte(numero);
        fichaRepository.save(ficha);
        eventos.ficha(ficha, Parte.FICHA, "mudou o número da sorte");
    }

    /**
     * Troca as tags de um NPC. Só o Mestre do jogo, e sem evento: o aviso da ficha chegaria
     * também ao jogador que vê o NPC.
     */
    @Transactional
    public Ficha atualizarTags(Long fichaId, List<String> tags) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        verificarAcessoMestreDoJogo(ficha, "mudar as tags");
        if (!ficha.isNpc()) {
            throw new ValidationException("Só NPCs têm tags.");
        }
        ficha.setTags(Tags.limpar(tags));
        return fichaRepository.save(ficha);
    }

    /**
     * Atualiza o campo visivelGlobalmente de um NPC.
     * Apenas MESTRE pode alterar visibilidade.
     */
    @Transactional
    public Ficha atualizarVisivelGlobalmente(Long fichaId, boolean visivelGlobalmente) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        if (!ficha.isNpc()) {
            throw new ValidationException("Só NPCs podem ficar visíveis para todos.");
        }
        verificarAcessoEscrita(ficha);
        ficha.setVisivelGlobalmente(visivelGlobalmente);
        eventos.visibilidade(ficha.getJogo().getId());
        return fichaRepository.save(ficha);
    }

    /**
     * Marca a ficha como ATIVA após validar que todos os campos obrigatórios estão preenchidos.
     *
     * <p>Idempotente: se a ficha já estiver ATIVA (ou COMPLETA — legado), retorna sem erro.</p>
     * <p>Campos obrigatórios: raça, classe, gênero, índole, presença.</p>
     *
     * @throws ValidationException se algum campo obrigatório estiver ausente
     */
    @Transactional
    public Ficha completar(Long fichaId) {
        // Trava antes de conferir. O kit é acertado nesta cópia: o recálculo precisa ver as referências
        // excluídas para limpá-las, e a leitura com JOIN FETCH já as traz vazias
        Ficha travada = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        FichaVidaService.exigirAbertaParaJogador(travada, verificarAcessoEscrita(travada));
        Map<String, String> faltaNoKit = travada.getStatus() == FichaStatus.RASCUNHO
                ? entregarKit(travada)
                : Map.of();

        // Solta a cópia para a leitura seguinte vir inteira do banco
        entityManager.flush();
        entityManager.detach(travada);
        Ficha ficha = fichaRepository.findByIdWithRelationships(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        if (FichaStatus.ATIVA.equals(ficha.getStatus()) || FichaStatus.COMPLETA.equals(ficha.getStatus())) {
            return ficha;
        }

        conferirCompletude(ficha, faltaNoKit);
        fichaValidationService.validarVantagensDoPerfil(ficha);
        PontosFichaService.PontosFicha totais = pontosFichaService.calcularTotais(ficha);
        validarSaldoDeAtributoEAptidao(ficha, totais);
        validarSaldoDeVantagem(ficha, totais);

        ficha.setStatus(FichaStatus.ATIVA);
        eventos.ficha(ficha, Parte.FICHA, "concluiu a ficha");
        return fichaRepository.save(ficha);
    }

    /** O que falta na ficha e no kit sai num erro só, para o jogador ver tudo de uma vez. */
    private void conferirCompletude(Ficha ficha, Map<String, String> faltaNoKit) {
        try {
            fichaValidationService.validarCompletude(ficha,
                    fichaDescricaoFisicaRepository.findByFichaId(ficha.getId()).orElse(null));
        } catch (ValidationException incompleta) {
            if (faltaNoKit.isEmpty()) {
                throw incompleta;
            }
            Map<String, String> erros = new LinkedHashMap<>(incompleta.getErrors());
            erros.putAll(faltaNoKit);
            throw new CampoForaDaRegraException(incompleta.getMessage(), erros);
        }
        if (!faltaNoKit.isEmpty()) {
            throw new CampoForaDaRegraException("Falta escolher o kit inicial", faltaNoKit);
        }
    }

    /**
     * Último acerto do kit antes de concluir: sai o que deixou de atender.
     *
     * @return as escolhas que faltam, por campo
     */
    private Map<String, String> entregarKit(Ficha ficha) {
        boolean mudou = kitInicialService.reconciliar(ficha);
        if (mudou || !kitInicialService.doKit(ficha.getId()).isEmpty()) {
            kitInicialService.aplicarEquipados(ficha, kitInicialService.equipados(ficha.getId()),
                    () -> recalcular(ficha));
        }
        Map<String, String> erros = new LinkedHashMap<>();
        if (ficha.isNpc()) {
            return erros;
        }
        kitInicialService.pendencias(ficha).forEach(g -> erros.put(
                "kit." + g.origem() + "." + g.numero(),
                "Escolha um item do grupo " + g.numero() + " da "
                        + (g.origem() == OrigemKit.CLASSE ? "classe " : "raça ") + g.origemNome()));
        return erros;
    }

    /**
     * O Mestre devolve a ficha ao rascunho, para o jogador refazer as escolhas. Sem efeito em quem
     * já está em rascunho; morta, abandonada e quem já renasceu não voltam.
     */
    @Transactional
    public Ficha reabrirCriacao(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoMestreDoJogo(ficha, "reabrir a criação da ficha");

        if (ficha.getStatus() == FichaStatus.RASCUNHO) {
            return ficha;
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new ValidationException("A criação de uma ficha "
                    + ficha.getStatus().name().toLowerCase(Locale.ROOT) + " não pode ser reaberta.");
        }
        if (Objects.requireNonNullElse(ficha.getRenascimentos(), 0) > 0
                || Objects.requireNonNullElse(ficha.getAscensoes(), 0) > 0) {
            throw new ValidationException("Este personagem já renasceu: a criação não pode ser reaberta.");
        }

        ficha.setStatus(FichaStatus.RASCUNHO);
        // O kit já foi entregue: o que se usou em jogo não volta nem é pedido de novo
        ficha.setKitFechado(true);
        // O que se gastar no rascunho não pode sair do atual depois, na conta aberta antes
        recuperacaoDoNivel.fecharConta(ficha);
        eventos.ficha(ficha, Parte.FICHA, "reabriu a criação da ficha");
        return fichaRepository.save(ficha);
    }

    /**
     * Altera o status de uma ficha (apenas Mestre).
     *
     * <p>Regras de transição:</p>
     * <ul>
     *   <li>Não pode alterar status de fichas em RASCUNHO (wizard incompleto)</li>
     *   <li>MORTA e ABANDONADA são estados finais — não há retorno para ATIVA</li>
     *   <li>Não aceita RASCUNHO ou COMPLETA como novo status via este endpoint</li>
     * </ul>
     *
     * @throws ValidationException se a transição de status for inválida
     */
    @Transactional
    public Ficha atualizarStatus(Long fichaId, FichaStatus novoStatus) {
        // Trava antes de ler: senão uma concessão de XP ao mesmo tempo enche a ficha que está morrendo
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoMestreDoJogo(ficha, "mudar a situação da ficha");

        FichaStatus statusAtual = ficha.getStatus();

        if (FichaStatus.RASCUNHO.equals(statusAtual)) {
            throw new ValidationException("Validação de status",
                    Map.of("status", "Não é possível mudar a situação de uma ficha em rascunho."));
        }

        if (FichaStatus.MORTA.equals(statusAtual) || FichaStatus.ABANDONADA.equals(statusAtual)) {
            throw new ValidationException("Validação de status",
                    Map.of("status", "A situação de uma ficha " + statusAtual.name().toLowerCase(Locale.ROOT) + " não pode mais ser mudada."));
        }

        if (FichaStatus.RASCUNHO.equals(novoStatus) || FichaStatus.COMPLETA.equals(novoStatus)) {
            throw new ValidationException("Validação de status",
                    Map.of("status", "A ficha não pode passar para " + novoStatus.name().toLowerCase(Locale.ROOT) + ". Escolha ativa, morta ou abandonada."));
        }

        ficha.setStatus(novoStatus);
        Ficha salva = fichaRepository.save(ficha);
        log.info("Status da ficha '{}' (ID: {}) alterado de {} para {} pelo Mestre",
                ficha.getNome(), fichaId, statusAtual, novoStatus);
        eventos.fichas(salva, "marcou uma ficha como " + novoStatus.name().toLowerCase(Locale.ROOT));
        return salva;
    }

    /**
     * Exclui (soft delete) um NPC. Apenas fichas com isNpc=true podem ser excluídas.
     * Fichas de jogadores nunca são deletadas (INCONS-02).
     *
     * @throws ValidationException se a ficha não for um NPC
     */
    @Transactional
    public void excluirNpc(Long fichaId) {
        // Com trava: não nasce companheiro enquanto o dono sai
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoMestreDoJogo(ficha, "excluir NPC");

        if (!ficha.isNpc()) {
            throw new ValidationException("Exclusão inválida",
                    Map.of("ficha", "Apenas NPCs podem ser excluídos. Fichas de jogadores nunca são deletadas."));
        }

        for (Ficha companheiro : fichaRepository.travarCompanheiros(fichaId)) {
            eventos.fichas(companheiro, "excluiu uma ficha");
            companheiro.delete();
            fichaRepository.save(companheiro);
        }
        eventos.fichas(ficha, "excluiu uma ficha");
        ficha.delete();
        fichaRepository.save(ficha);
        log.info("NPC '{}' (ID: {}) excluído pelo Mestre", ficha.getNome(), fichaId);
    }

    /**
     * Concede XP a uma ficha (Mestre only) e recalcula o nível automaticamente.
     * XP é aditivo: soma ao total existente, nunca substitui.
     * Nível nunca desce, mesmo com configurações inconsistentes.
     * Retorna o FichaResumoResponse atualizado com os novos pontos disponíveis.
     */
    @Transactional
    public FichaResumoResponse concederXp(Long fichaId, ConcederXpRequest request) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoMestreDoJogo(ficha, "conceder XP");
        companheirosService.exigirXpProprio(ficha);

        int nivelAnterior = ficha.getNivel() != null ? ficha.getNivel() : 1;
        long xpAnterior = ficha.getXp() != null ? ficha.getXp() : 0L;
        LimiteDaFicha.XP.conferirSoma(xpAnterior, request.xp());
        long novoXp = xpAnterior + request.xp();
        ficha.setXp(novoXp);

        int novoNivel = xpDoNivel.aoMudar(ficha, xpAnterior, novoXp, nivelAnterior)
                .filter(n -> n >= 1).orElse(nivelAnterior);

        if (novoNivel > nivelAnterior) {
            ficha.setNivel(novoNivel);
            log.info("Level up! Ficha '{}' (ID: {}) avancou do nivel {} para {}",
                    ficha.getNome(), fichaId, nivelAnterior, novoNivel);
            fichaRepository.save(ficha);

            // Conceder vantagens pré-definidas para cada nível atingido (suporta pulo de níveis)
            for (int n = nivelAnterior + 1; n <= novoNivel; n++) {
                vantagemAutoConcessaoService.concederVantagensParaNivel(ficha, n);
            }
            habilidadeProgressaoService.aoAlcancar(ficha, nivelAnterior, novoNivel);

            companheirosService.crescer(ficha, nivelAnterior);
            recalcular(ficha);
        } else {
            fichaRepository.save(ficha);
        }
        boolean recuperou = recuperacaoDoNivel.aposMudarDeNivel(ficha, nivelAnterior);

        xpLancamentos.registrar(ficha, TipoLancamentoXp.CONCESSAO, request.xp(), nivelAnterior, request.motivo(), null);
        eventos.ficha(ficha, Parte.FICHA, "deu " + request.xp() + " de XP");
        companheirosService.acompanharDono(ficha);
        return fichaResumoService.getResumo(fichaId).comSubida(novoNivel > nivelAnterior, recuperou);
    }

    /** XP e renascimentos são do Mestre. A tela manda a ficha inteira, então o valor atual passa. */
    private void verificarValoresDoMestre(Ficha ficha, UpdateFichaRequest request) {
        boolean mudaXp = request.xp() != null
                && request.xp() != Objects.requireNonNullElse(ficha.getXp(), 0L).longValue();
        boolean mudaRenascimentos = request.renascimentos() != null
                && request.renascimentos() != Objects.requireNonNullElse(ficha.getRenascimentos(), 0).intValue();
        if ((mudaXp || mudaRenascimentos) && renascimentoRepository
                .findFirstByFichaIdAndInformadoIsNullAndDesfeitoEmIsNullOrderByIdDesc(ficha.getId()).isPresent()) {
            throw new ConflictException(mudaRenascimentos
                    ? "Este personagem já renasceu aqui. Use Renascer ou desfaça antes."
                    : "Este personagem já renasceu aqui. Para mudar o XP, use Conceder XP.");
        }
        if (mudaRenascimentos && renascimentoRepository
                .findFirstByFichaIdAndInformadoIsTrueAndDesfeitoEmIsNullOrderByIdDesc(ficha.getId()).isPresent()) {
            throw new ConflictException(
                    "Este personagem tem ciclos passados informados. Acerte por Já renasceu antes.");
        }
        if (!(mudaXp || mudaRenascimentos) || authorizationService.isAdmin()) {
            return;
        }
        if (!jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), getUsuarioAtual().getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException("Somente o Mestre pode mudar o XP e os renascimentos da ficha.");
        }
    }

    /** Os números já vieram na cópia: sem o registro, zerar o informe dela não saberia quanto tirar. */
    private void copiarInforme(Long fichaId, Ficha copia) {
        renascimentoRepository.findFirstByFichaIdAndInformadoIsTrueAndDesfeitoEmIsNullOrderByIdDesc(fichaId)
                .ifPresent(informe -> renascimentoRepository.save(FichaRenascimento.builder()
                        .ficha(copia).informado(true).foto(informe.getFoto())
                        .tipo(informe.getTipo()).numero(informe.getNumero())
                        .nivelAntes(informe.getNivelAntes()).xpAntes(informe.getXpAntes())
                        .nivelDosCiclos(informe.getNivelDosCiclos())
                        .autorNome(informe.getAutorNome())
                        .build()));
    }

    /** Sem saldo de pontos, o jogador daria ao companheiro o que quisesse. */
    private void exigirMestreEmCompanheiro(Ficha ficha) {
        if (ficha.ehCompanheiro() && !jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), getUsuarioAtual().getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException("Só o Mestre muda os números de um companheiro.");
        }
    }

    private void aplicarRegrasDeCompanheiro(Ficha ficha, UpdateFichaRequest request) {
        // A tela manda a ficha inteira: o valor atual passa
        if (request.renascimentos() != null
                && request.renascimentos() != Objects.requireNonNullElse(ficha.getRenascimentos(), 0).intValue()) {
            throw new ValidationException("Um companheiro acompanha o dono e não renasce.");
        }
        if (request.racaId() != null || request.classeId() != null || request.generoId() != null
                || request.indoleId() != null || request.presencaId() != null) {
            throw new ValidationException("Companheiro não tem raça nem classe.");
        }
        if (request.tipoCompanheiro() != null) {
            if (request.tipoCompanheiro().isBlank()) {
                throw new ValidationException("Informe o tipo do companheiro.");
            }
            ficha.setTipoCompanheiro(request.tipoCompanheiro());
        }
    }

    private void verificarAcessoMestreDoJogo(Ficha ficha, String acao) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        if (!isMestre) {
            throw new ForbiddenException("Acesso negado: somente o Mestre pode " + acao + ".");
        }
    }

    /**
     * Atualiza os valores de atributos de uma ficha em lote.
     *
     * <p>Valida que nenhum atributo (base) excede o limitador do nível atual.
     * Recalcula todos os valores derivados após salvar.</p>
     *
     * @param fichaId  ID da ficha
     * @param requests lista de atualizações de atributos
     * @return lista de FichaAtributo atualizada
     */
    @Transactional
    public List<FichaAtributo> atualizarAtributos(Long fichaId, List<AtualizarAtributoRequest> requests) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        boolean mestre = verificarAcessoEscrita(ficha);
        FichaVidaService.exigirAbertaParaJogador(ficha, mestre);
        exigirMestreEmCompanheiro(ficha);

        Integer teto = fichaValidationService.tetoDeAtributo(ficha);

        completarSubRegistros(ficha);
        int divida = dividaDeAtributo(ficha);

        List<FichaAtributo> alterados = new ArrayList<>();
        Map<Long, int[]> antes = new HashMap<>();   // base e nível gravados
        for (AtualizarAtributoRequest req : requests) {
            FichaAtributo fichaAtributo = fichaAtributoRepository
                    .findByFichaIdAndAtributoConfigId(fichaId, req.atributoConfigId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Este atributo não existe nesta ficha: " + req.atributoConfigId()));

            int somaAnterior = baseMaisNivel(fichaAtributo);
            antes.putIfAbsent(req.atributoConfigId(), new int[]{Objects.requireNonNullElse(fichaAtributo.getBase(), 0),
                    Objects.requireNonNullElse(fichaAtributo.getNivel(), 0)});
            if (req.base() != null) fichaAtributo.setBase(req.base());
            LimiteDaFicha.NIVEL_DE_ATRIBUTO.conferir(req.nivel(), fichaAtributo.getNivel());
            if (req.nivel() != null) fichaAtributo.setNivel(req.nivel());
            // "outros" é calculado (raça, vantagens, itens): o valor recebido é ignorado
            // O limitador só barra quem sobe: quem já passou do teto segue salvando e baixando
            if (baseMaisNivel(fichaAtributo) > somaAnterior) alterados.add(fichaAtributo);
        }

        // Com os pontos já aplicados; a exceção desfaz a transação
        List<String> excedidos = fichaValidationService.atributosAcimaDoTeto(alterados, teto);
        if (!excedidos.isEmpty()) {
            throw new ValidationException("Atributos acima do limitador do nível " + ficha.getNivel()
                    + " (" + teto + "): " + String.join(", ", excedidos));
        }

        List<FichaAtributo> todosAtributos = fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
        if (naoTiraPontos(ficha, mestre)) {
            exigirSemTirarPontos(todosAtributos.stream()
                    .filter(a -> {
                        int[] gravado = antes.get(a.getAtributoConfig().getId());
                        return gravado != null && (Objects.requireNonNullElse(a.getBase(), 0) < gravado[0]
                                || Objects.requireNonNullElse(a.getNivel(), 0) < gravado[1]);
                    })
                    .map(a -> a.getAtributoConfig().getNome())
                    .toList());
        }
        if (!ficha.semSaldoDePontos()) {
            fichaValidationService.validarPontosAtributo(
                    todosAtributos, pontosFichaService.calcularTotais(ficha), divida);
        }
        fichaAtributoRepository.saveAll(todosAtributos);

        recuperacaoDoNivel.acompanhar(ficha, () -> recalcular(ficha));

        log.info("Atributos da ficha {} atualizados em lote ({} itens)", fichaId, requests.size());
        eventos.ficha(ficha, Parte.FICHA, "mudou os atributos");
        return fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
    }

    /**
     * Atualiza os valores de aptidões de uma ficha em lote.
     *
     * <p>Recalcula todos os valores derivados após salvar.</p>
     *
     * @param fichaId  ID da ficha
     * @param requests lista de atualizações de aptidões
     * @return lista de FichaAptidao atualizada
     */
    @Transactional
    public List<FichaAptidao> atualizarAptidoes(Long fichaId, List<AtualizarAptidaoRequest> requests) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        boolean mestre = verificarAcessoEscrita(ficha);
        FichaVidaService.exigirAbertaParaJogador(ficha, mestre);
        exigirMestreEmCompanheiro(ficha);
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.APTIDOES);

        completarSubRegistros(ficha);
        int divida = dividaDeAptidao(ficha);

        Map<Long, Integer> antes = new HashMap<>();   // só do que o pedido manda com base
        for (AtualizarAptidaoRequest req : requests) {
            FichaAptidao fichaAptidao = fichaAptidaoRepository
                    .findByFichaIdAndAptidaoConfigId(fichaId, req.aptidaoConfigId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Esta aptidão não existe nesta ficha: " + req.aptidaoConfigId()));

            if (req.base() != null) {
                antes.putIfAbsent(req.aptidaoConfigId(), Objects.requireNonNullElse(fichaAptidao.getBase(), 0));
                fichaAptidao.setBase(req.base());
            }
            // "classe" é calculada e nunca vem do cliente; "sorte" é do Mestre
            if (req.sorte() != null && mestre) fichaAptidao.setSorte(req.sorte());
        }

        // Com a config: aptidão excluída fica de fora e os pontos dela voltam ao saldo
        List<FichaAptidao> todasAptidoes = fichaAptidaoRepository.findByFichaIdWithConfig(fichaId);
        if (naoTiraPontos(ficha, mestre)) {
            exigirSemTirarPontos(todasAptidoes.stream()
                    .filter(a -> antes.containsKey(a.getAptidaoConfig().getId())
                            && Objects.requireNonNullElse(a.getBase(), 0) < antes.get(a.getAptidaoConfig().getId()))
                    .map(a -> a.getAptidaoConfig().getNome())
                    .toList());
        }
        if (!ficha.semSaldoDePontos()) {
            fichaValidationService.validarPontosAptidao(
                    todasAptidoes, pontosFichaService.calcularTotais(ficha), divida);
        }
        if (!mestre) {
            exigirRequisitosDeQuemSobe(ficha, todasAptidoes, antes);
        }
        fichaAptidaoRepository.saveAll(todasAptidoes);

        recalcular(ficha);

        log.info("Aptidões da ficha {} atualizadas em lote ({} itens)", fichaId, requests.size());
        eventos.ficha(ficha, Parte.FICHA, "mudou as aptidões");
        return fichaAptidaoRepository.findByFichaIdWithConfig(fichaId);
    }

    @Transactional
    public void marcarAptidaoFavorita(Long fichaId, Long aptidaoConfigId, boolean favorita) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        FichaVidaService.exigirAbertaParaJogador(ficha, verificarAcessoEscrita(ficha));
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.APTIDOES);

        List<FichaAptidao> aptidoes = fichaAptidaoRepository.findByFichaIdWithConfig(fichaId);
        FichaAptidao aptidao = aptidoes.stream()
                .filter(a -> a.getAptidaoConfig().getId().equals(aptidaoConfigId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Esta aptidão não existe nesta ficha: " + aptidaoConfigId));
        if (favorita == Boolean.TRUE.equals(aptidao.getFavorita())) {
            return;
        }
        if (favorita && aptidoes.stream().filter(a -> Boolean.TRUE.equals(a.getFavorita())).count() >= MAXIMO_DE_FAVORITAS) {
            throw new BusinessException("Você já tem " + MAXIMO_DE_FAVORITAS + " favoritas. Tire uma antes.");
        }
        aptidao.setFavorita(favorita);
        fichaAptidaoRepository.save(aptidao);
        eventos.ficha(ficha, Parte.FICHA, "mudou as aptidões favoritas");
    }

    /**
     * Lista os atributos de uma ficha, ordenados por ordemExibicao do AtributoConfig.
     *
     * @param fichaId ID da ficha
     * @return lista de FichaAtributo ordenada
     */
    public List<FichaAtributo> listarAtributos(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        return fichaAtributoRepository.findByFichaIdWithConfigOrdenado(fichaId);
    }

    /**
     * Lista as aptidões de uma ficha, ordenadas por ordemExibicao do AptidaoConfig.
     *
     * @param fichaId ID da ficha
     * @return lista de FichaAptidao ordenada
     */
    public List<FichaAptidao> listarAptidoes(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        if (!partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.APTIDOES)) {
            return List.of();
        }
        return fichaAptidaoRepository.findByFichaIdWithConfigOrdenado(fichaId);
    }

    /**
     * Condições das aptidões da ficha, por id de configuração. Jogo sem condição não lê a ficha.
     */
    public Map<Long, List<RequisitoDaFichaResponse>> requisitosDasAptidoes(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        var porAptidao = aptidaoRequisitoService.doJogo(ficha.getJogo().getId());
        if (porAptidao.isEmpty()) {
            return Map.of();
        }
        var situacao = avaliadorRequisitos.situacaoDe(ficha);
        Map<Long, List<RequisitoDaFichaResponse>> resposta = new HashMap<>();
        porAptidao.forEach((aptidaoId, requisitos) ->
                resposta.put(aptidaoId, avaliadorRequisitos.conferir(ficha, situacao, requisitos)));
        return resposta;
    }

    // ==================== PRIVADOS ====================

    /** Só quem sobe é conferido, com a ficha como fica depois do pedido inteiro. */
    private void exigirRequisitosDeQuemSobe(Ficha ficha, List<FichaAptidao> aptidoes, Map<Long, Integer> antes) {
        List<FichaAptidao> subiram = aptidoes.stream()
                .filter(a -> antes.containsKey(a.getAptidaoConfig().getId())
                        && a.getBase() > antes.get(a.getAptidaoConfig().getId()))
                .toList();
        if (subiram.isEmpty()) {
            return;
        }
        var porAptidao = aptidaoRequisitoService.doJogo(ficha.getJogo().getId());
        if (porAptidao.isEmpty()) {
            return;
        }
        var situacao = avaliadorRequisitos.situacaoDe(ficha);
        String faltas = subiram.stream()
                .map(a -> avaliadorRequisitos.recusa(ficha, situacao, a.getAptidaoConfig().getNome(),
                        porAptidao.getOrDefault(a.getAptidaoConfig().getId(), List.of())))
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
        if (!faltas.isEmpty()) {
            throw new ValidationException(faltas);
        }
    }

    private static int baseMaisNivel(FichaAtributo atributo) {
        return Objects.requireNonNullElse(atributo.getBase(), 0)
                + Objects.requireNonNullElse(atributo.getNivel(), 0);
    }

    private int dividaDeAtributo(Ficha ficha) {
        return Math.max(0, PontosFichaService.atributosGastos(
                        fichaAtributoRepository.findByFichaIdWithConfig(ficha.getId()))
                - pontosFichaService.calcularTotais(ficha).atributo());
    }

    private int dividaDeAptidao(Ficha ficha) {
        return Math.max(0, PontosFichaService.aptidoesGastas(
                        fichaAptidaoRepository.findByFichaIdWithConfig(ficha.getId()))
                - pontosFichaService.calcularTotais(ficha).aptidao());
    }

    /** O rascunho aceita ficar devendo; concluído, não. NPC e companheiro não validam. */
    private void validarSaldoDeAtributoEAptidao(Ficha ficha, PontosFichaService.PontosFicha totais) {
        if (ficha.semSaldoDePontos()) {
            return;
        }
        fichaValidationService.validarPontosAtributo(
                fichaAtributoRepository.findByFichaIdWithConfig(ficha.getId()), totais);
        if (partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.APTIDOES)) {
            fichaValidationService.validarPontosAptidao(
                    fichaAptidaoRepository.findByFichaIdWithConfig(ficha.getId()), totais);
        }
    }

    /** Trocar raça ou classe pode deixar compras acima do saldo: não se conclui assim. NPC não valida. */
    private void validarSaldoDeVantagem(Ficha ficha, PontosFichaService.PontosFicha totais) {
        if (ficha.semSaldoDePontos()) {
            return;
        }
        int faltam = PontosFichaService.vantagensGastas(
                fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()))
                - totais.vantagem();
        if (faltam > 0) {
            // Só o Mestre retira vantagem: ao jogador se diz o que ele pode fazer
            boolean mestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                    ficha.getJogo().getId(), getUsuarioAtual().getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
            throw new BusinessException((faltam == 1 ? "Falta 1 ponto" : "Faltam " + faltam + " pontos")
                    + " de vantagem" + (mestre
                            ? ": retire alguma vantagem ou dê mais pontos."
                            : ". Peça ao Mestre para retirar uma vantagem ou escolha outra raça ou classe."));
        }
    }

    /**
     * Classe ou raça excluída depois de usada na ficha vira vazia: o Hibernate não consegue
     * carregar o registro escondido pelo soft delete e nada mais salvaria.
     */
    private void limparReferenciasExcluidas(Ficha ficha) {
        if (ficha.getRaca() != null && !racaRepository.existsById(ficha.getRaca().getId())) {
            ficha.setRaca(null);
        }
        if (ficha.getClasse() != null && !classeRepository.existsById(ficha.getClasse().getId())) {
            ficha.setClasse(null);
        }
    }

    /**
     * Cria os sub-registros que faltam na ficha, zerados: todos numa ficha nova, e os de
     * configuração criada depois numa ficha antiga. Os existentes não são tocados.
     */
    private void completarSubRegistros(Ficha ficha) {
        Long fichaId = ficha.getId();
        // Mesma trava das ações da sessão, antes de ler: o recálculo não grava por cima de um dano.
        fichaRepository.findByIdParaAlterar(fichaId);
        // Lida antes da trava, a ficha pode ter XP e nível velhos: relê o que ficou gravado
        entityManager.refresh(ficha);
        Long jogoId = ficha.getJogo().getId();

        fichaAtributoRepository.saveAll(faltantes(
                atributoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                AtributoConfig::getId,
                fichaAtributoRepository.findByFichaId(fichaId), a -> a.getAtributoConfig().getId(),
                config -> FichaAtributo.builder().ficha(ficha).atributoConfig(config).build()));

        fichaAptidaoRepository.saveAll(faltantes(
                aptidaoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                AptidaoConfig::getId,
                fichaAptidaoRepository.findByFichaId(fichaId), a -> a.getAptidaoConfig().getId(),
                config -> FichaAptidao.builder().ficha(ficha).aptidaoConfig(config).build()));

        fichaBonusRepository.saveAll(faltantes(
                bonusConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                BonusConfig::getId,
                fichaBonusRepository.findByFichaId(fichaId), b -> b.getBonusConfig().getId(),
                config -> FichaBonus.builder().ficha(ficha).bonusConfig(config).build()));

        fichaVidaMembroRepository.saveAll(faltantes(
                membroCorpoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                MembroCorpoConfig::getId,
                fichaVidaMembroRepository.findByFichaId(fichaId), m -> m.getMembroCorpoConfig().getId(),
                config -> FichaVidaMembro.builder().ficha(ficha).membroCorpoConfig(config).build()));

        fichaProspeccaoRepository.saveAll(faltantes(
                dadoProspeccaoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                DadoProspeccaoConfig::getId,
                fichaProspeccaoRepository.findByFichaId(fichaId), p -> p.getDadoProspeccaoConfig().getId(),
                config -> FichaProspeccao.builder().ficha(ficha).dadoProspeccaoConfig(config).build()));

        if (fichaVidaRepository.findByFichaId(fichaId).isEmpty()) {
            fichaVidaRepository.save(FichaVida.builder().ficha(ficha).build());
        }
        if (fichaEssenciaRepository.findByFichaId(fichaId).isEmpty()) {
            fichaEssenciaRepository.save(FichaEssencia.builder().ficha(ficha).build());
        }
        if (fichaAmeacaRepository.findByFichaId(fichaId).isEmpty()) {
            fichaAmeacaRepository.save(FichaAmeaca.builder().ficha(ficha).build());
        }
        if (fichaDescricaoFisicaRepository.findByFichaId(fichaId).isEmpty()) {
            fichaDescricaoFisicaRepository.save(FichaDescricaoFisica.builder().ficha(ficha).build());
        }
    }

    /** Os registros a criar: um por configuração que a ficha ainda não tem. */
    private <C, R> List<R> faltantes(List<C> configs, Function<C, Long> idDaConfig,
                                     List<R> existentes, Function<R, Long> configDoRegistro,
                                     Function<C, R> criar) {
        Set<Long> jaTem = existentes.stream().map(configDoRegistro).collect(Collectors.toSet());
        return configs.stream()
                .filter(config -> !jaTem.contains(idDaConfig.apply(config)))
                .map(criar)
                .toList();
    }

    /**
     * Copia todos os sub-registros da ficha original para a nova ficha com os mesmos valores.
     * Usa queries com JOIN FETCH para evitar N+1 ao acessar configs durante cópia.
     */
    private void copiarSubRegistros(Long fichaOrigemId, Ficha novaFicha, boolean peloMestre) {
        fichaAjusteRepository.saveAll(fichaAjusteRepository.findByFichaIdOrderById(fichaOrigemId).stream()
                .map(a -> FichaAjuste.builder()
                        .ficha(novaFicha)
                        .alvo(a.getAlvo())
                        .alvoConfigId(a.getAlvoConfigId())
                        .valor(a.getValor())
                        .nome(a.getNome())
                        .categoria(a.getCategoria())
                        .cicloRenascimentos(a.getCicloRenascimentos())
                        .cicloAscensoes(a.getCicloAscensoes())
                        .build())
                .toList());

        // FichaAtributo
        List<FichaAtributo> atributos = fichaAtributoRepository.findByFichaIdWithConfig(fichaOrigemId);
        List<FichaAtributo> copiaAtributos = atributos.stream()
                .map(a -> FichaAtributo.builder()
                        .ficha(novaFicha)
                        .atributoConfig(a.getAtributoConfig())
                        .base(a.getBase())
                        .nivel(a.getNivel())
                        .outros(a.getOutros())
                        .total(a.getTotal())
                        .impeto(a.getImpeto())
                        .outrosGuardados(a.getOutrosGuardados())
                        .build())
                .toList();
        fichaAtributoRepository.saveAll(copiaAtributos);

        // FichaAptidao
        List<FichaAptidao> aptidoes = fichaAptidaoRepository.findByFichaIdWithConfig(fichaOrigemId);
        List<FichaAptidao> copiaAptidoes = aptidoes.stream()
                .map(a -> FichaAptidao.builder()
                        .ficha(novaFicha)
                        .aptidaoConfig(a.getAptidaoConfig())
                        .base(a.getBase())
                        .sorte(a.getSorte())
                        .classe(a.getClasse())
                        .outros(a.getOutros())
                        .total(a.getTotal())
                        .favorita(a.getFavorita())
                        .build())
                .toList();
        fichaAptidaoRepository.saveAll(copiaAptidoes);

        // FichaBonus
        List<FichaBonus> bonus = fichaBonusRepository.findByFichaIdWithConfig(fichaOrigemId);
        List<FichaBonus> copiaBonus = bonus.stream()
                .map(b -> FichaBonus.builder()
                        .ficha(novaFicha)
                        .bonusConfig(b.getBonusConfig())
                        .base(b.getBase())
                        .vantagens(b.getVantagens())
                        .classe(b.getClasse())
                        .itens(b.getItens())
                        .gloria(b.getGloria())
                        .outros(b.getOutros())
                        .total(b.getTotal())
                        .build())
                .toList();
        fichaBonusRepository.saveAll(copiaBonus);

        // FichaVida
        fichaVidaRepository.findByFichaId(fichaOrigemId).ifPresent(v -> {
            FichaVida copiaVida = FichaVida.builder()
                    .ficha(novaFicha)
                    .vt(v.getVt())
                    .outros(v.getOutros())
                    .vidaTotal(v.getVidaTotal())
                    .vidaAtual(v.getVidaTotal())
                    .build();
            fichaVidaRepository.save(copiaVida);
        });

        // FichaVidaMembro
        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaIdWithConfig(fichaOrigemId);
        List<FichaVidaMembro> copiaMembros = membros.stream()
                .map(m -> FichaVidaMembro.builder()
                        .ficha(novaFicha)
                        .membroCorpoConfig(m.getMembroCorpoConfig())
                        .vida(m.getVida())
                        .danoRecebido(0)
                        .build())
                .toList();
        fichaVidaMembroRepository.saveAll(copiaMembros);

        // FichaEssencia
        fichaEssenciaRepository.findByFichaId(fichaOrigemId).ifPresent(e -> {
            FichaEssencia copiaEssencia = FichaEssencia.builder()
                    .ficha(novaFicha)
                    .renascimentos(e.getRenascimentos())
                    .vantagens(e.getVantagens())
                    .outros(e.getOutros())
                    .total(e.getTotal())
                    .essenciaAtual(e.getTotal())
                    .build();
            fichaEssenciaRepository.save(copiaEssencia);
        });

        // FichaAmeaca
        fichaAmeacaRepository.findByFichaId(fichaOrigemId).ifPresent(a -> {
            FichaAmeaca copiaAmeaca = FichaAmeaca.builder()
                    .ficha(novaFicha)
                    .itens(a.getItens())
                    .titulos(a.getTitulos())
                    .renascimentos(a.getRenascimentos())
                    .outros(a.getOutros())
                    .total(a.getTotal())
                    .build();
            fichaAmeacaRepository.save(copiaAmeaca);
        });

        // FichaProspeccao
        List<FichaProspeccao> prospeccoes = fichaProspeccaoRepository.findByFichaIdWithConfig(fichaOrigemId);
        List<FichaProspeccao> copiaProspeccoes = prospeccoes.stream()
                .map(p -> FichaProspeccao.builder()
                        .ficha(novaFicha)
                        .dadoProspeccaoConfig(p.getDadoProspeccaoConfig())
                        .quantidade(p.getQuantidade())
                        .build())
                .toList();
        fichaProspeccaoRepository.saveAll(copiaProspeccoes);

        // FichaVantagem — copia vantagens com os mesmos níveis, custos e origem
        List<FichaVantagem> vantagens = fichaVantagemRepository.findByFichaIdWithConfig(fichaOrigemId);
        List<FichaVantagem> copiaVantagens = vantagens.stream()
                .map(fv -> FichaVantagem.builder()
                        .ficha(novaFicha)
                        .vantagemConfig(fv.getVantagemConfig())
                        .nivelAtual(fv.getNivelAtual())
                        .custoPago(fv.getCustoPago())
                        .pontosDevolvidos(fv.getPontosDevolvidos())
                        .concedidoPeloMestre(fv.getConcedidoPeloMestre())
                        .origem(fv.getOrigem())
                        .revogadaPeloMestre(fv.getRevogadaPeloMestre())
                        .build())
                .toList();
        fichaVantagemRepository.saveAll(copiaVantagens);

        // As que o Mestre retirou vão junto, como retiradas: a raça e a classe não as devolvem à cópia
        fichaVantagemRepository.saveAll(fichaVantagemRepository.findRevogadas(fichaOrigemId).stream()
                .map(fv -> {
                    FichaVantagem retirada = FichaVantagem.builder()
                            .ficha(novaFicha)
                            .vantagemConfig(fv.getVantagemConfig())
                            .nivelAtual(fv.getNivelAtual())
                            .custoPago(fv.getCustoPago())
                            .concedidoPeloMestre(fv.getConcedidoPeloMestre())
                            .origem(fv.getOrigem())
                            .pontosDevolvidos(fv.getPontosDevolvidos())
                            .build();
                    retirada.delete();
                    return retirada;
                })
                .toList());

        // FichaHabilidade
        fichaHabilidadeRepository.saveAll(fichaHabilidadeRepository.findByFichaIdComConfig(fichaOrigemId).stream()
                .map(h -> FichaHabilidade.builder()
                        .ficha(novaFicha)
                        .habilidadeConfig(h.getHabilidadeConfig())
                        .anteriores(new ArrayList<>(h.getAnteriores()))
                        .nome(h.getNome())
                        .danoEfeito(h.getDanoEfeito())
                        .descricao(h.getDescricao())
                        .custoEssencia(h.getCustoEssencia())
                        .build())
                .toList());

        // FichaDescricaoFisica
        FichaDescricaoFisica.FichaDescricaoFisicaBuilder descricaoFisica =
                FichaDescricaoFisica.builder().ficha(novaFicha);
        fichaDescricaoFisicaRepository.findByFichaId(fichaOrigemId).ifPresent(d -> descricaoFisica
                .altura(d.getAltura())
                .peso(d.getPeso())
                .idade(d.getIdade())
                .descricaoOlhos(d.getDescricaoOlhos())
                .descricaoCabelos(d.getDescricaoCabelos())
                .descricaoPele(d.getDescricaoPele())
                .origem(d.getOrigem())
                .foraDaRacaLiberado(d.getForaDaRacaLiberado()));
        fichaDescricaoFisicaRepository.save(descricaoFisica.build());

        // FichaItem
        // O que só o Mestre entrega não se multiplica pela cópia que o jogador faz
        List<FichaItem> itensDeOrigem = fichaItemRepository.findByFichaId(fichaOrigemId).stream()
                .filter(i -> peloMestre || i.getItemConfig() == null || !i.getItemConfig().soOMestreEntrega())
                .toList();
        List<FichaItem> itensNovos = fichaItemRepository.saveAll(itensDeOrigem.stream()
                .map(i -> FichaItem.builder()
                        .ficha(novaFicha)
                        .itemConfig(i.getItemConfig())
                        .nome(i.getNome())
                        .equipado(i.isEquipado())
                        .duracaoAtual(i.getDuracaoAtual())
                        .quantidade(i.getQuantidade())
                        .peso(i.getPeso())
                        .notas(i.getNotas())
                        .raridade(i.getRaridade())
                        .adicionadoPor(i.getAdicionadoPor())
                        // Sem kit, o item copiado é um item comum da Mochila
                        .origemKit(Boolean.TRUE.equals(novaFicha.getKitFechado()) ? null : i.getOrigemKit())
                        .kitEquipamentoId(Boolean.TRUE.equals(novaFicha.getKitFechado()) ? null : i.getKitEquipamentoId())
                        .build())
                .toList());
        for (int i = 0; i < itensDeOrigem.size(); i++) {
            FichaItem novo = itensNovos.get(i);
            // A coleção do item novo fica em dia: o recálculo da cópia lê o item que está na memória
            novo.getEfeitosProprios().addAll(fichaItemEfeitoRepository.saveAll(
                    itensDeOrigem.get(i).getEfeitosProprios().stream()
                            .map(e -> FichaItemEfeito.builder()
                                    .fichaItem(novo)
                                    .alvo(e.getAlvo())
                                    .alvoConfigId(e.getAlvoConfigId())
                                    .valor(e.getValor())
                                    .nome(e.getNome())
                                    .build())
                            .toList()));
            novo.getDadivas().addAll(fichaItemDadivaRepository.saveAll(
                    itensDeOrigem.get(i).getDadivas().stream()
                            .filter(d -> peloMestre || !d.dadivaOuVazia().soOMestreEntrega())
                            .map(d -> d.copiaPara(novo))
                            .toList()));
        }

        log.debug("Sub-registros copiados para ficha '{}' (ID: {}): {} atributos, {} aptidões, {} bônus, {} membros, {} prospecções, {} vantagens",
                novaFicha.getNome(), novaFicha.getId(),
                copiaAtributos.size(), copiaAptidoes.size(), copiaBonus.size(),
                copiaMembros.size(), copiaProspeccoes.size(), copiaVantagens.size());
    }

    /**
     * Verifica se o usuário atual pode LER a ficha.
     * Para NPCs: só o Mestre (e o ADMIN com liberação).
     */
    private void verificarAcessoLeitura(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return; // Mestre vê tudo
        }

        // Números de NPC são do Mestre; o ADMIN com liberação segue lendo
        if (ficha.isNpc()) {
            if (!authorizationService.isAdmin() || !fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(
                    ficha.getId(), usuarioAtual.getId())) {
                throw new ForbiddenException("Acesso negado: você não tem acesso às estatísticas deste NPC.");
            }
            authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
            return;
        }

        // Jogador só vê suas próprias fichas
        if (!usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
    }

    /**
     * Verifica se o usuário atual pode ESCREVER na ficha.
     * NPCs só podem ser editados pelo Mestre.
     *
     * @return se quem pede é o Mestre
     */
    private boolean verificarAcessoEscrita(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return true; // Mestre pode editar qualquer ficha
        }

        // NPCs só podem ser editados pelo Mestre
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só podem ser editados pelo Mestre.");
        }

        // Jogador só edita suas próprias fichas
        if (!usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você só pode editar suas próprias fichas.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
        return false;
    }

    /** No rascunho (e na criação reaberta) os pontos ainda estão sendo distribuídos. */
    private boolean naoTiraPontos(Ficha ficha, boolean mestre) {
        return !mestre && ficha.getStatus() != FichaStatus.RASCUNHO
                && !partesDoJogoService.doJogo(ficha.getJogo().getId()).jogadorRedistribuiPontos();
    }

    private static void exigirSemTirarPontos(List<String> nomes) {
        if (!nomes.isEmpty()) {
            throw new BusinessException("Neste jogo, só o Mestre tira pontos já distribuídos: "
                    + String.join(", ", nomes) + ".");
        }
    }

    private String normalizarFiltroNome(String nome) {
        if (nome == null) {
            return null;
        }

        String nomeNormalizado = nome.trim();
        return nomeNormalizado.isEmpty() ? null : nomeNormalizado;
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

    /**
     * Valida as regras de negócio e recalcula os valores derivados da ficha.
     * Tolerante a configurações ausentes (nível, atributos etc.).
     * Usa queries com JOIN FETCH para evitar N+1 ao acessar configs durante validação.
     */
    private void validarERecalcular(Ficha ficha, int dividaAtributo, int dividaAptidao) {
        Long fichaId = ficha.getId();
        Long jogoId = ficha.getJogo().getId();

        // Carregar sub-registros (JOIN FETCH para evitar N+1)
        List<FichaAtributo> atributos = fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
        List<FichaAptidao> aptidoes = partesDoJogoService.ligada(jogoId, ParteDoJogo.APTIDOES)
                ? fichaAptidaoRepository.findByFichaIdWithConfig(fichaId)
                : List.of();

        // Validações de negócio (null-safe)
        fichaValidationService.validarTudo(ficha, atributos, aptidoes,
                pontosFichaService.calcularTotais(ficha), dividaAtributo, dividaAptidao);

        // Recalcular valores derivados
        recalcular(ficha);
    }

    private static void recusarInsolita(ClassePersonagem classe, boolean isMestre) {
        if (Boolean.TRUE.equals(classe.getInsolita()) && !isMestre) {
            throw new ForbiddenException("Classe '" + classe.getNome() + "' é insólita: só o Mestre a concede.");
        }
    }

    /**
     * Ponto de entrada público para recalcular uma ficha a partir do seu ID.
     * Usado pelo FichaItemService ao equipar/desequipar/remover itens.
     *
     * @param fichaId ID da ficha a recalcular
     */
    @Transactional
    public void recalcularFicha(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        recalcular(ficha);
    }

    /**
     * Refaz o nível pelo XP (a tabela de níveis mudou) e recalcula. Quem sobe recebe as vantagens
     * pré-definidas dos níveis alcançados; sem nível configurado para o XP, mantém o atual.
     */
    @Transactional
    public void refazerNivelPeloXp(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        int anterior = ficha.getNivel() != null ? ficha.getNivel() : 1;
        // O dono tem id menor e já foi refeito. Pelo XP copiado, sem o acréscimo dele, o companheiro o passaria
        int novo = companheirosService.refazerPeloDono(ficha) ? ficha.getNivel()
                : xpDoNivel.semPerder(ficha, ficha.getXp() != null ? ficha.getXp() : 0L, anterior)
                .map(nivel -> Math.max(1, nivel))
                .orElse(anterior);
        if (novo != anterior) {
            ficha.setNivel(novo);
            fichaRepository.save(ficha);
            for (int n = anterior + 1; n <= novo; n++) {
                vantagemAutoConcessaoService.concederVantagensParaNivel(ficha, n);
            }
            habilidadeProgressaoService.aoAlcancar(ficha, anterior, novo);
            companheirosService.crescer(ficha, anterior);
        }
        recalcular(ficha);
    }

    /**
     * Carrega todos os sub-registros da ficha, recalcula e persiste.
     * Usa queries com JOIN FETCH para evitar N+1 ao acessar configs durante recálculo.
     *
     * <p>Carrega ClasseBonus, ClasseAptidaoBonus e FichaVantagem com efeitos
     * da classe/raça da ficha (se houver) para aplicar bônus completos.</p>
     */
    private void recalcular(Ficha ficha) {
        Long fichaId = ficha.getId();
        limparReferenciasExcluidas(ficha);
        completarSubRegistros(ficha);

        List<FichaAtributo> atributos = fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
        List<FichaAptidao> aptidoes = fichaAptidaoRepository.findByFichaIdWithConfig(fichaId);
        List<FichaBonus> bonus = fichaBonusRepository.findByFichaIdWithConfig(fichaId);

        FichaVida vida = fichaVidaRepository.findByFichaId(fichaId).orElse(null);
        if (vida == null) return;

        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaIdWithConfig(fichaId);
        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(fichaId).orElse(null);
        FichaAmeaca ameaca = fichaAmeacaRepository.findByFichaId(fichaId).orElse(null);

        if (essencia == null || ameaca == null) return;

        // Carregar RacaBonusAtributo para evitar N+1 dentro do calculation service (GAP-CALC-03)
        List<RacaBonusAtributo> racaBonusAtributos = ficha.getRaca() != null
                ? racaBonusAtributoRepository.findByRacaIdWithAtributo(ficha.getRaca().getId())
                : List.of();

        // Carregar ClasseBonus e ClasseAptidaoBonus para evitar N+1 (GAP-CALC-01 / GAP-CALC-02)
        List<ClasseBonus> classeBonus = ficha.getClasse() != null
                ? classeBonusRepository.findByClasseIdWithBonusConfig(ficha.getClasse().getId())
                : List.of();
        List<ClasseAptidaoBonus> classeAptidaoBonus = ficha.getClasse() != null
                ? classeAptidaoBonusRepository.findByClasseIdWithAptidao(ficha.getClasse().getId())
                : List.of();

        // Carregar FichaVantagem com efeitos para aplicarEfeitosVantagens (Spec 007 T1)
        List<FichaVantagem> vantagens = itensQueDao.valendo(fichaId,
                fichaVantagemRepository.findByFichaIdWithEfeitos(fichaId));

        // Carregar DadoProspeccaoConfig e FichaProspeccao para DADO_UP (Spec 007 T5)
        List<DadoProspeccaoConfig> dadosOrdenados = ficha.getJogo() != null
                ? dadoProspeccaoConfigRepository.findByJogoIdOrderByOrdemExibicao(ficha.getJogo().getId())
                : List.of();
        List<FichaProspeccao> prospeccoes = fichaProspeccaoRepository.findByFichaIdWithConfig(fichaId);

        // Carregar itens equipados com efeitos para Passo 6 (Spec 016 T5)
        List<FichaItem> itensEquipados = fichaItemRepository.findEquipadosWithEfeitos(fichaId);

        // Recalcular tudo
        fichaCalculationService.recalcular(
                ficha, atributos, aptidoes, bonus, vida, membros, essencia, ameaca,
                racaBonusAtributos, classeBonus, classeAptidaoBonus, vantagens,
                dadosOrdenados, prospeccoes, itensEquipados,
                partesDoJogoService.doJogo(ficha.getJogo().getId()),
                efeitosTemporariosService.daFicha(fichaId),
                calculados -> cargaService.efeitos(ficha, calculados));

        // Persistir sub-registros recalculados
        fichaAtributoRepository.saveAll(atributos);
        fichaAptidaoRepository.saveAll(aptidoes);
        fichaBonusRepository.saveAll(bonus);
        fichaVidaRepository.save(vida);
        fichaVidaMembroRepository.saveAll(membros);
        fichaEssenciaRepository.save(essencia);
        fichaAmeacaRepository.save(ameaca);
        fichaProspeccaoRepository.saveAll(prospeccoes);
    }
}
