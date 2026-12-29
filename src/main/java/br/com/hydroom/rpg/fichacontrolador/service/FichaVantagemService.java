package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.service.AvaliadorRequisitos.Situacao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.response.VantagemDisponivelResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoTitulo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Service para gerenciamento de vantagens de fichas.
 *
 * <p>Regras de negocio:</p>
 * <ul>
 *   <li>Vantagens do tipo VANTAGEM sao compradas com custo de pontos</li>
 *   <li>Vantagens do tipo INSOLITUS sao concedidas pelo Mestre sem custo de pontos</li>
 *   <li>Pre-requisitos devem ser atendidos antes de comprar (exceto Insolitus)</li>
 *   <li>Nivel nao pode ultrapassar o nivelMaximo</li>
 *   <li>Mestre pode revogar qualquer vantagem (soft delete)</li>
 *   <li>Em rascunho o dono desfaz o que comprou: retira ou baixa o nivel</li>
 * </ul>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaVantagemService {

    private static final Set<TipoPreRequisito> ETAPAS =
            EnumSet.of(TipoPreRequisito.RENASCIMENTO, TipoPreRequisito.ASCENSAO);

    private static final String SO_DE_ITEM = "Esta vantagem só vem de um item ou do Mestre.";
    private static final String SO_O_MESTRE_DA = "Só o Mestre pode dar esta desvantagem";
    private static final String O_PERFIL_JA_DA = "Sua raça ou classe já dá esta desvantagem";
    private static final String SUBIR_DEIXA_DEVENDO =
            "Subir esta desvantagem deixaria o saldo de pontos negativo. Peça ao Mestre.";

    private final FichaRepository fichaRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final VantagemConfigRepository vantagemConfigRepository;
    private final VantagemPreRequisitoRepository vantagemPreRequisitoRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final FormulaEvaluatorService formulaEvaluatorService;
    private final PontosFichaService pontosFichaService;
    private final PartesDoJogoService partesDoJogoService;
    private final AvaliadorRequisitos avaliador;
    private final FichaService fichaService;
    private final RecuperacaoDoNivel recuperacaoDoNivel;
    private final FichaTituloService fichaTituloService;
    private final FichaValidationService fichaValidationService;
    private final Eventos eventos;
    private final VantagemAutoConcessaoService vantagemAutoConcessaoService;
    private final VisibilidadeDeVantagens visibilidade;

    /**
     * Compra uma vantagem para uma ficha.
     *
     * @param fichaId ID da ficha
     * @param vantagemConfigId ID da configuração de vantagem
     * @return FichaVantagem criada
     */
    @Transactional
    public FichaVantagem comprar(Long fichaId, Long vantagemConfigId) {
        // Antes de qualquer leitura: o recálculo não grava por cima do que o Mestre acabou de mudar
        fichaRepository.findByIdParaAlterar(fichaId);

        // 1. Buscar ficha (com os relacionamentos: raça ou classe excluída vem vazia)
        Ficha ficha = fichaRepository.findByIdWithRelationships(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        // 2. Verificar acesso de escrita
        verificarAcessoEscrita(ficha);
        exigirMestreEmCompanheiro(ficha);

        // 3. Verificar se já existe
        Optional<FichaVantagem> revogada = linhaRevogada(fichaId, vantagemConfigId);

        // 4. Buscar VantagemConfig
        VantagemConfig vantagemConfig = vantagemConfigRepository.findById(vantagemConfigId)
                .filter(doJogo(ficha.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Vantagem não encontrada: " + vantagemConfigId));

        if (vantagemConfig.getTipoVantagem() == TipoVantagem.INSOLITUS) {
            // O Insólitus que o jogador não vê responde como o que não existe
            if (!visibilidade.noJogo(ficha.getJogo().getId()).ve(vantagemConfigId)) {
                throw new ResourceNotFoundException("Vantagem não encontrada: " + vantagemConfigId);
            }
            throw new BusinessException("'" + vantagemConfig.getNome()
                    + "' é um Insólitus: não pode ser comprado, apenas concedido pelo Mestre.");
        }

        boolean desvantagem = vantagemConfig.getTipoVantagem() == TipoVantagem.DESVANTAGEM;
        boolean titulo = vantagemConfig.getTipoVantagem() == TipoVantagem.TITULO;
        boolean soDeItem = Boolean.TRUE.equals(vantagemConfig.getSoDeItem());
        boolean mestre = (desvantagem || titulo || soDeItem) && ehMestre(ficha);
        if (soDeItem && !mestre) {
            throw new BusinessException(SO_DE_ITEM);
        }
        if (titulo && !mestre) {
            throw new BusinessException("Só o Mestre dá títulos");
        }
        if (desvantagem && !mestre) {
            if (!Boolean.TRUE.equals(vantagemConfig.getPermiteEscolhaJogador())) {
                throw new BusinessException(SO_O_MESTRE_DA);
            }
            exigirRascunho(ficha);
            // Escolher de novo a que o Mestre tirou da raça ou da classe renderia pontos
            if (vantagemAutoConcessaoService.idsDoPerfil(ficha).contains(vantagemConfigId)) {
                throw new BusinessException(O_PERFIL_JA_DA);
            }
        }

        // 5. Verificar pré-requisitos (lógica polimórfica OR-por-tipo AND-entre-tipos)
        // O que o Mestre dá (maldição, título) não confere pré-requisito
        List<VantagemPreRequisito> preRequisitos = mestre ? List.of()
                : vantagemPreRequisitoRepository.findByVantagemId(vantagemConfigId);
        if (!preRequisitos.isEmpty()) {
            verificarPreRequisitosPolimorficos(ficha, "comprar '" + vantagemConfig.getNome() + "'", preRequisitos);
        }

        // 6. Calcular custo para nível 1
        int custo = desvantagem || titulo || soDeItem ? 0 : comMinimo(vantagemConfig,
                formulaEvaluatorService.calcularCustoVantagem(vantagemConfig.getFormulaCusto(), 0, 1));
        if (!titulo && !soDeItem) {
            validarSaldo(ficha, custo);
        }

        // 7. Criar (ou restaurar a revogada) e salvar FichaVantagem
        FichaVantagem fichaVantagem = novaOuRestaurada(revogada, ficha, vantagemConfig);
        fichaVantagem.setCustoPago(custo);
        fichaVantagem.setPontosDevolvidos(pontosDevolvidos(vantagemConfig, 1));
        fichaVantagem.setConcedidoPeloMestre(mestre);
        fichaVantagem.setOrigem(mestre ? OrigemVantagem.MESTRE : OrigemVantagem.JOGADOR);

        fichaVantagem = fichaVantagemRepository.save(fichaVantagem);
        if (titulo) {
            fichaTituloService.aoReceber(ficha, TipoTitulo.CADASTRADO, fichaVantagem.getId());
        }
        recuperacaoDoNivel.acompanhar(ficha, () -> fichaService.recalcularFicha(fichaId));
        log.info("Vantagem '{}' comprada para ficha {} (custo: {})", vantagemConfig.getNome(), fichaId, custo);
        String feito = titulo ? "deu o título " : desvantagem ? (mestre ? "deu a desvantagem " : "pegou a desvantagem ")
                : mestre ? "deu a vantagem " : "comprou a vantagem ";
        eventos.ficha(ficha, Parte.VANTAGENS, feito + vantagemConfig.getNome());
        if (titulo) {
            // O título aparece junto do nome: quem só vê o NPC também precisa reler
            eventos.ficha(ficha, Parte.FICHA, feito + vantagemConfig.getNome());
        }
        return fichaVantagem;
    }

    /**
     * Aumenta o nível de uma vantagem já comprada.
     *
     * @param fichaId ID da ficha
     * @param fichaVantagemId ID da FichaVantagem
     * @return FichaVantagem atualizada
     */
    @Transactional
    public FichaVantagem aumentarNivel(Long fichaId, Long fichaVantagemId) {
        ItensQueDao.recusarSeVemDoItem(fichaVantagemId);
        // Antes de qualquer leitura: o recálculo não grava por cima do que o Mestre acabou de mudar
        travarFicha(fichaId);

        // Antes da vantagem, para a ficha dela já vir com raça ou classe excluída vazia
        fichaRepository.findByIdWithRelationships(fichaId);

        // 1. Buscar FichaVantagem
        FichaVantagem fichaVantagem = fichaVantagemRepository.findById(fichaVantagemId)
                .orElseThrow(() -> new ResourceNotFoundException("Vantagem da ficha não encontrada: " + fichaVantagemId));

        // 2. Verificar que pertence à ficha correta
        if (!fichaVantagem.getFicha().getId().equals(fichaId)) {
            throw new ForbiddenException("Esta vantagem não pertence à ficha informada.");
        }

        // 3. Verificar acesso de escrita
        verificarAcessoEscrita(fichaVantagem.getFicha());
        exigirMestreEmCompanheiro(fichaVantagem.getFicha());

        boolean desvantagem = fichaVantagem.getVantagemConfig().getTipoVantagem() == TipoVantagem.DESVANTAGEM;
        boolean soDeItem = Boolean.TRUE.equals(fichaVantagem.getVantagemConfig().getSoDeItem());
        boolean mestre = (desvantagem || soDeItem) && ehMestre(fichaVantagem.getFicha());
        if (soDeItem && !mestre) {
            throw new BusinessException(SO_DE_ITEM);
        }
        if (desvantagem && !mestre) {
            if (!comprada(fichaVantagem)
                    || !Boolean.TRUE.equals(fichaVantagem.getVantagemConfig().getPermiteEscolhaJogador())) {
                throw new BusinessException(SO_O_MESTRE_DA);
            }
            exigirRascunho(fichaVantagem.getFicha());
        }

        // Quem comprou só sobe mantendo os requisitos; o que o Mestre ou a classe deu, não
        if (comprada(fichaVantagem) && !mestre) {
            verificarPreRequisitosPolimorficos(fichaVantagem.getFicha(),
                    "subir '" + fichaVantagem.getVantagemConfig().getNome() + "'",
                    vantagemPreRequisitoRepository.findByVantagemId(fichaVantagem.getVantagemConfig().getId()));
        }

        // 4. Verificar se pode subir nível
        if (!fichaVantagem.podeSubirNivel()) {
            throw new ValidationException(
                    "A vantagem '" + fichaVantagem.getVantagemConfig().getNome()
                    + "' já está no nível máximo (" + fichaVantagem.getVantagemConfig().getNivelMaximo() + ")."
            );
        }

        // 5. Incrementar nível
        int novoNivel = fichaVantagem.getNivelAtual() + 1;

        // 6. Cobrar o novo nível. O modo é lido uma vez, com a ficha já travada
        int cobrado = desvantagem || soDeItem ? 0 : comMinimo(fichaVantagem.getVantagemConfig(),
                formulaEvaluatorService.custoDoProximoNivel(
                        fichaVantagem.getVantagemConfig().getFormulaCusto(), fichaVantagem.getNivelAtual(),
                        fichaVantagem.getCustoPago(), modoDeCustoDoJogo(fichaVantagem.getFicha())));
        int novoCusto = desvantagem ? 0 : fichaVantagem.getCustoPago() + cobrado;
        if (!soDeItem) {
            validarSaldo(fichaVantagem.getFicha(), cobrado);
        }
        if (desvantagem && !mestre
                && subirDeixaDevendo(fichaVantagem, saldoDeVantagem(fichaVantagem.getFicha()))) {
            throw new BusinessException(SUBIR_DEIXA_DEVENDO);
        }
        fichaVantagem.setNivelAtual(novoNivel);
        fichaVantagem.setCustoPago(novoCusto);
        // Desvantagem da classe ou raça não devolve ponto, nem quando sobe
        if (desvantagem && fichaVantagem.getOrigem() != OrigemVantagem.SISTEMA) {
            fichaVantagem.setPontosDevolvidos(pontosDevolvidos(fichaVantagem.getVantagemConfig(), novoNivel));
        }

        fichaVantagem = fichaVantagemRepository.save(fichaVantagem);
        recuperacaoDoNivel.acompanhar(fichaVantagem.getFicha(), () -> fichaService.recalcularFicha(fichaId));
        log.info("Vantagem '{}' da ficha {} subiu para nível {} (custo: {})",
                fichaVantagem.getVantagemConfig().getNome(), fichaId, novoNivel, novoCusto);
        eventos.ficha(fichaVantagem.getFicha(), Parte.VANTAGENS, "subiu " + fichaVantagem.getVantagemConfig().getNome() + " para o nível " + novoNivel);
        return fichaVantagem;
    }

    /**
     * Concede um Insolitus (vantagem especial) a uma ficha.
     * Apenas o Mestre pode conceder. Sem custo de pontos, sem verificacao de pre-requisitos.
     *
     * @param fichaId ID da ficha
     * @param vantagemConfigId ID da VantagemConfig (deve ser tipo INSOLITUS)
     * @return FichaVantagem criada
     */
    @Transactional
    public FichaVantagem concederInsolitus(Long fichaId, Long vantagemConfigId) {
        // 1. Buscar ficha
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        // 2. Verificar que usuario e Mestre
        verificarAcessoMestre(ficha);

        // 3. Verificar se ja existe
        Optional<FichaVantagem> revogada = linhaRevogada(fichaId, vantagemConfigId);

        // 4. Buscar VantagemConfig
        VantagemConfig vantagemConfig = vantagemConfigRepository.findById(vantagemConfigId)
                .filter(doJogo(ficha.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Vantagem não encontrada: " + vantagemConfigId));

        // 5. Verificar que e do tipo INSOLITUS
        if (vantagemConfig.getTipoVantagem() != TipoVantagem.INSOLITUS) {
            throw new ValidationException(
                    "A vantagem '" + vantagemConfig.getNome() + "' não é do tipo Insólitus. "
                    + "Vantagens comuns são compradas, não concedidas.");
        }

        // 6. Criar (ou restaurar a revogada) FichaVantagem sem custo
        FichaVantagem fichaVantagem = novaOuRestaurada(revogada, ficha, vantagemConfig);
        fichaVantagem.setCustoPago(0);
        fichaVantagem.setConcedidoPeloMestre(true);
        fichaVantagem.setOrigem(OrigemVantagem.MESTRE);

        fichaVantagem = fichaVantagemRepository.save(fichaVantagem);
        fichaService.recalcularFicha(fichaId);
        log.info("Insólitus '{}' concedido pelo Mestre para ficha {} (custo: 0)",
                vantagemConfig.getNome(), fichaId);
        eventos.ficha(ficha, Parte.VANTAGENS, "concedeu " + vantagemConfig.getNome());
        return fichaVantagem;
    }

    /**
     * Revoga uma vantagem de uma ficha (soft delete).
     * O Mestre revoga qualquer vantagem (inclusive Insolitus). O dono da ficha só retira, em
     * rascunho, a vantagem ou desvantagem que comprou, sem deixar dependentes nem saldo negativo.
     *
     * @param fichaId ID da ficha
     * @param fichaVantagemId ID da FichaVantagem
     */
    @Transactional
    public void revogarVantagem(Long fichaId, Long fichaVantagemId) {
        ItensQueDao.recusarSeVemDoItem(fichaVantagemId);
        // Antes de qualquer leitura: o saldo conferido é o que vale na hora de gravar
        travarFicha(fichaId);
        fichaRepository.findByIdWithRelationships(fichaId);

        // 1 e 2. Buscar a FichaVantagem, que tem de ser desta ficha
        FichaVantagem fichaVantagem = daFicha(fichaId, fichaVantagemId);

        // 3. Mestre, ou o dono tirando o que comprou
        Ficha ficha = fichaVantagem.getFicha();
        boolean mestre = ehMestre(ficha);
        if (!mestre) {
            exigirDonoQueDesfaz(fichaVantagem, comprada(fichaVantagem));
            exigirSemDependentes(fichaVantagem, null);
            int devolvidos = Objects.requireNonNullElse(fichaVantagem.getPontosDevolvidos(), 0);
            if (!ficha.semSaldoDePontos() && devolvidos > 0 && saldoDeVantagem(ficha) < devolvidos) {
                throw new BusinessException(
                        "Você já usou os pontos desta desvantagem. Peça ao Mestre para retirá-la.");
            }
        }

        // 4. A que o Mestre tirou fica marcada e não volta sozinha, mesmo recomprada e retirada
        // pelo jogador. A outra sai de vez, para a raça ou a classe poderem dar a mesma desvantagem
        if (mestre || Boolean.TRUE.equals(fichaVantagem.getRevogadaPeloMestre())) {
            fichaVantagem.delete();
            fichaVantagemRepository.save(fichaVantagem);
            if (mestre) {
                fichaTituloService.aoRetirar(ficha, fichaVantagemId);
            }
        } else {
            fichaVantagemRepository.delete(fichaVantagem);
            fichaVantagemRepository.flush();
            vantagemAutoConcessaoService.concederDoPerfil(ficha);
        }
        // Devolver o que foi comprado desfaz o que a compra somou na vida e na essência
        if (comprada(fichaVantagem)) {
            recuperacaoDoNivel.acompanhar(ficha, () -> fichaService.recalcularFicha(fichaId));
        } else {
            fichaService.recalcularFicha(fichaId);
        }
        log.info("Vantagem '{}' revogada da ficha {}",
                fichaVantagem.getVantagemConfig().getNome(), fichaId);
        eventos.ficha(fichaVantagem.getFicha(), Parte.VANTAGENS, "retirou " + fichaVantagem.getVantagemConfig().getNome());
        if (fichaVantagem.getVantagemConfig().getTipoVantagem() == TipoVantagem.TITULO) {
            eventos.ficha(fichaVantagem.getFicha(), Parte.FICHA,
                    "retirou " + fichaVantagem.getVantagemConfig().getNome());
        }
    }

    /**
     * Tira um nível e devolve o que ele custou. Mesma permissão de retirar; o dono também baixa o
     * que ele mesmo subiu numa vantagem da classe ou raça. O Mestre baixa qualquer uma.
     */
    @Transactional
    public FichaVantagem baixarNivel(Long fichaId, Long fichaVantagemId) {
        ItensQueDao.recusarSeVemDoItem(fichaVantagemId);
        travarFicha(fichaId);
        fichaRepository.findByIdWithRelationships(fichaId);

        FichaVantagem fichaVantagem = daFicha(fichaId, fichaVantagemId);
        Ficha ficha = fichaVantagem.getFicha();
        VantagemConfig config = fichaVantagem.getVantagemConfig();
        boolean desvantagem = config.getTipoVantagem() == TipoVantagem.DESVANTAGEM;
        boolean mestre = ehMestre(ficha);
        if (!mestre) {
            // A desvantagem da classe ou raça só o Mestre sobe, então só ele baixa
            boolean doPerfil = !desvantagem && fichaVantagem.getOrigem() == OrigemVantagem.SISTEMA
                    && !Boolean.TRUE.equals(fichaVantagem.getConcedidoPeloMestre());
            exigirDonoQueDesfaz(fichaVantagem, comprada(fichaVantagem) || doPerfil);
        }
        if (fichaVantagem.getNivelAtual() <= 1) {
            throw new ValidationException("'" + config.getNome() + "' já está no nível 1. "
                    + (mestre || comprada(fichaVantagem) ? "Retire a vantagem."
                            : "Ela vem da classe ou raça e não baixa mais."));
        }
        int novoNivel = fichaVantagem.getNivelAtual() - 1;
        if (!mestre) {
            exigirSemDependentes(fichaVantagem, novoNivel);
        }

        int pago = fichaVantagem.getCustoPago();
        int novoCusto = Math.min(pago, custoAte(fichaVantagem, novoNivel));
        if (desvantagem && fichaVantagem.getOrigem() != OrigemVantagem.SISTEMA) {
            int antes = Objects.requireNonNullElse(fichaVantagem.getPontosDevolvidos(), 0);
            int depois = Math.min(antes, pontosDevolvidos(config, novoNivel));
            if (!mestre && !ficha.semSaldoDePontos() && antes > depois && saldoDeVantagem(ficha) < antes - depois) {
                throw new BusinessException(
                        "Você já usou os pontos desta desvantagem. Peça ao Mestre para baixá-la.");
            }
            fichaVantagem.setPontosDevolvidos(depois);
        }
        fichaVantagem.setNivelAtual(novoNivel);
        fichaVantagem.setCustoPago(novoCusto);
        FichaVantagem salva = fichaVantagemRepository.save(fichaVantagem);
        if (comprada(salva) || pago > 0) {
            recuperacaoDoNivel.acompanhar(ficha, () -> fichaService.recalcularFicha(fichaId));
        } else {
            fichaService.recalcularFicha(fichaId);
        }
        log.info("Vantagem '{}' da ficha {} baixou para nível {} (custo: {})",
                config.getNome(), fichaId, novoNivel, novoCusto);
        eventos.ficha(ficha, Parte.VANTAGENS, "baixou " + config.getNome() + " para o nível " + novoNivel);
        return salva;
    }

    /** Soma dos níveis até {@code nivel} no modo do jogo. O nível 1 que não foi comprado é de graça. */
    private int custoAte(FichaVantagem fichaVantagem, int nivel) {
        if (fichaVantagem.getCustoPago() == 0) {
            return 0;
        }
        String formula = fichaVantagem.getVantagemConfig().getFormulaCusto();
        int primeiro = comprada(fichaVantagem) ? 1 : 2;
        if (nivel < primeiro) {
            return 0;
        }
        VantagemConfig config = fichaVantagem.getVantagemConfig();
        IntStream porNivel = IntStream.rangeClosed(primeiro, nivel)
                .map(n -> formulaEvaluatorService.calcularCustoVantagem(formula, 0, n));
        // No total cada subida cobra a diferença até f(n): fórmula que diminui não devolve ponto
        if (modoDeCustoDoJogo(fichaVantagem.getFicha()) == ModoCustoVantagem.TOTAL) {
            return porNivel.reduce(0, (pago, custo) -> pago + comMinimo(config, Math.max(0, custo - pago)));
        }
        return porNivel.map(custo -> comMinimo(config, custo)).sum();
    }

    private FichaVantagem daFicha(Long fichaId, Long fichaVantagemId) {
        FichaVantagem fichaVantagem = fichaVantagemRepository.findById(fichaVantagemId)
                .orElseThrow(() -> new ResourceNotFoundException("Vantagem da ficha não encontrada: " + fichaVantagemId));
        if (!fichaVantagem.getFicha().getId().equals(fichaId)) {
            throw new ForbiddenException("Esta vantagem não pertence à ficha informada.");
        }
        return fichaVantagem;
    }

    /** O dono só desfaz em rascunho, e nunca título, Insólitus nem o que não é dele. */
    private void exigirDonoQueDesfaz(FichaVantagem fichaVantagem, boolean dele) {
        Ficha ficha = fichaVantagem.getFicha();
        verificarAcessoEscrita(ficha);
        exigirMestreEmCompanheiro(ficha);
        TipoVantagem tipo = fichaVantagem.getVantagemConfig().getTipoVantagem();
        if (!dele || (tipo != TipoVantagem.VANTAGEM && tipo != TipoVantagem.DESVANTAGEM)) {
            throw new ForbiddenException("Apenas o Mestre pode realizar esta operação.");
        }
        if (ficha.getStatus() != FichaStatus.RASCUNHO) {
            throw new ForbiddenException("A ficha já foi finalizada. Peça ao Mestre.");
        }
    }

    /**
     * Recusa quando outra vantagem comprada deixaria de ter o requisito.
     *
     * @param novoNivel nível que a vantagem passa a ter; nulo quando ela sai
     */
    private void exigirSemDependentes(FichaVantagem fichaVantagem, Integer novoNivel) {
        Ficha ficha = fichaVantagem.getFicha();
        Long configId = fichaVantagem.getVantagemConfig().getId();
        Situacao agora = avaliador.situacaoDe(ficha);
        Map<Long, Integer> niveis = new HashMap<>(agora.vantagens());
        if (novoNivel == null) {
            niveis.remove(configId);
        } else {
            niveis.put(configId, novoNivel);
        }
        Situacao depois = new Situacao(niveis, agora.atributos(), agora.aptidoes(), agora.temAptidoes(), agora.visao(),
                agora.bonus());

        List<String> dependentes = fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                .filter(v -> comprada(v) && !v.getId().equals(fichaVantagem.getId()))
                .filter(v -> {
                    List<VantagemPreRequisito> deVantagem = vantagemPreRequisitoRepository
                            .findByVantagemId(v.getVantagemConfig().getId()).stream()
                            .filter(p -> p.getTipo() == TipoPreRequisito.VANTAGEM)
                            .toList();
                    return deVantagem.stream().anyMatch(p -> avaliador.verificarPreRequisito(ficha, agora, p))
                            && deVantagem.stream().noneMatch(p -> avaliador.verificarPreRequisito(ficha, depois, p));
                })
                .map(v -> v.getVantagemConfig().getNome())
                .sorted()
                .toList();
        if (!dependentes.isEmpty()) {
            throw new ValidationException("Retire antes: " + String.join(", ", dependentes));
        }
    }

    /** Trava a ficha; sem ela (excluída, ou de jogo excluído) nada do que é dela é lido. */
    private void travarFicha(Long fichaId) {
        fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    /**
     * Lista todas as vantagens de uma ficha.
     *
     * @param fichaId ID da ficha
     * @return Lista de FichaVantagem
     */
    public List<FichaVantagem> listar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        return fichaVantagemRepository.findByFichaIdWithConfig(fichaId);
    }

    /**
     * Uma linha por vantagem do jogo (menos Insólitus), com o que a ficha pode ou não comprar.
     * Uma vantagem mal configurada vira motivo na própria linha, nunca erro da lista.
     */
    public List<VantagemDisponivelResponse> listarDisponiveis(Long fichaId) {
        // Com os relacionamentos: raça ou classe excluída vem vazia em vez de estourar ao ler o nome
        Ficha ficha = fichaRepository.findByIdWithRelationships(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        Map<Long, FichaVantagem> possuidas = fichaVantagemRepository.findByFichaIdWithConfig(fichaId).stream()
                .collect(Collectors.toMap(fv -> fv.getVantagemConfig().getId(), fv -> fv));
        int saldo = saldoDeVantagem(ficha);
        Map<Long, List<VantagemPreRequisito>> preRequisitos = vantagemPreRequisitoRepository
                .findByJogoId(ficha.getJogo().getId()).stream()
                .collect(Collectors.groupingBy(p -> p.getVantagem().getId()));
        Situacao situacao = avaliador.situacaoDe(ficha);
        boolean mestre = ehMestre(ficha);
        ModoCustoVantagem modo = modoDeCustoDoJogo(ficha);
        Set<Long> doPerfil = mestre ? Set.of() : vantagemAutoConcessaoService.idsDoPerfil(ficha);
        boolean comEtapas = partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.RENASCIMENTO);

        return vantagemConfigRepository.findByJogoIdOrderByOrdemExibicao(ficha.getJogo().getId()).stream()
                // Insólitus e título são dados pelo Mestre: não se compram
                .filter(config -> config.getTipoVantagem() != TipoVantagem.INSOLITUS
                        && config.getTipoVantagem() != TipoVantagem.TITULO)
                // Desvantagem que o jogador não pode escolher só aparece se a ficha já a tem
                .filter(config -> mestre || config.getTipoVantagem() != TipoVantagem.DESVANTAGEM
                        || Boolean.TRUE.equals(config.getPermiteEscolhaJogador())
                        || possuidas.containsKey(config.getId()))
                // A que só vem de item não se compra: o jogador só a vê se a ficha já a tem
                .filter(config -> mestre || !Boolean.TRUE.equals(config.getSoDeItem())
                        || possuidas.containsKey(config.getId()))
                // Sem renascimento no jogo, o que o exige some; o que a ficha já tem fica
                .filter(config -> comEtapas || possuidas.containsKey(config.getId())
                        || preRequisitos.getOrDefault(config.getId(), List.of()).stream()
                                .noneMatch(p -> ETAPAS.contains(p.getTipo())))
                .map(config -> avaliar(ficha, config, possuidas.get(config.getId()), saldo,
                        preRequisitos.getOrDefault(config.getId(), List.of()), situacao, mestre,
                        doPerfil.contains(config.getId()), modo))
                .toList();
    }

    private VantagemDisponivelResponse avaliar(Ficha ficha, VantagemConfig config,
                                               FichaVantagem possuida, int saldo,
                                               List<VantagemPreRequisito> preRequisitos, Situacao situacao,
                                               boolean mestre, boolean doPerfil,
                                               ModoCustoVantagem modo) {
        boolean comprada = possuida != null && comprada(possuida);
        boolean desvantagem = config.getTipoVantagem() == TipoVantagem.DESVANTAGEM;
        boolean soDeItem = Boolean.TRUE.equals(config.getSoDeItem());
        boolean mestreDa = mestre && (desvantagem || soDeItem);
        // O Mestre não precisa de pré-requisito para dar uma desvantagem ou a que só vem de item
        List<String> faltando = (possuida == null && !mestreDa) || comprada
                ? motivosDePreRequisitos(ficha, situacao, preRequisitos) : List.of();
        // Comprada que perdeu o perfil ou um requisito: aparece, mas não trava o salvar
        boolean irregular = comprada
                && (!(jaRecomecou(ficha) ? motivosDePreRequisitos(ficha, situacao, semOQueRecomeca(preRequisitos))
                        : faltando).isEmpty() || FichaValidationService.foraDoPerfil(ficha, preRequisitos));
        boolean noMaximo = possuida != null && !possuida.podeSubirNivel();

        List<String> motivos = new ArrayList<>();
        Integer custo = null;
        if (noMaximo) {
            motivos.add("Já está no nível máximo");
            motivos.addAll(faltando);
        } else {
            if (!mestreDa) {
                motivos.addAll(faltando);
            }
            if (soDeItem && !mestre) {
                motivos.add(SO_DE_ITEM);
            } else if (desvantagem && !mestre) {
                if (possuida != null && (!comprada || !Boolean.TRUE.equals(config.getPermiteEscolhaJogador()))) {
                    motivos.add(SO_O_MESTRE_DA);
                } else if (ficha.getStatus() != FichaStatus.RASCUNHO) {
                    motivos.add("Só na criação");
                } else if (possuida == null && doPerfil) {
                    motivos.add(O_PERFIL_JA_DA);
                } else if (possuida != null && subirDeixaDevendo(possuida, saldo)) {
                    motivos.add(SUBIR_DEIXA_DEVENDO);
                }
            }

            custo = soDeItem ? Integer.valueOf(0) : custoDoProximoNivel(config, possuida, modo);
            if (custo == null) {
                motivos.add("Fórmula de custo inválida");
            } else if (!ficha.semSaldoDePontos() && custo > 0 && custo > saldo) {
                int faltam = custo - saldo;
                motivos.add(faltam == 1 ? "Falta 1 ponto" : "Faltam " + faltam + " pontos");
            }
        }

        return new VantagemDisponivelResponse(
                config.getId(),
                possuida != null ? possuida.getNivelAtual() : 0,
                config.getNivelMaximo(),
                custo,
                motivos.isEmpty(),
                motivos,
                new VantagemDisponivelResponse.ExclusivaDe(
                        nomesDeRaca(preRequisitos), nomesDeClasse(preRequisitos)),
                FichaValidationService.foraDoPerfil(ficha, preRequisitos),
                irregular);
    }

    private static boolean jaRecomecou(Ficha ficha) {
        return Objects.requireNonNullElse(ficha.getRenascimentos(), 0) > 0
                || Objects.requireNonNullElse(ficha.getAscensoes(), 0) > 0;
    }

    /** Nível, atributo e o bônus que vem deles voltam ao começo: quem já cumpriu e recomeçou não fica irregular. */
    private static List<VantagemPreRequisito> semOQueRecomeca(List<VantagemPreRequisito> preRequisitos) {
        return preRequisitos.stream()
                .filter(p -> p.getTipo() != TipoPreRequisito.NIVEL && p.getTipo() != TipoPreRequisito.ATRIBUTO
                        && p.getTipo() != TipoPreRequisito.BONUS)
                .toList();
    }

    /** Pontos que subir um nível ainda custa; nulo no nível máximo ou com fórmula inválida. */
    public Integer custoProximoNivel(FichaVantagem fichaVantagem, ModoCustoVantagem modo) {
        // Quem só vem do item não se sobe; a elevada por item cobra a partir do que foi comprado
        Integer comprado = fichaVantagem.nivelComprado();
        if (comprado == null) {
            return null;
        }
        FichaVantagem gravada = comprado.equals(fichaVantagem.getNivelAtual()) ? fichaVantagem
                : FichaVantagem.builder().ficha(fichaVantagem.getFicha())
                        .vantagemConfig(fichaVantagem.getVantagemConfig()).nivelAtual(comprado)
                        .custoPago(fichaVantagem.getCustoPago()).origem(fichaVantagem.getOrigem())
                        .concedidoPeloMestre(fichaVantagem.getConcedidoPeloMestre()).build();
        if (!gravada.podeSubirNivel()) {
            return null;
        }
        return Boolean.TRUE.equals(gravada.getVantagemConfig().getSoDeItem()) ? Integer.valueOf(0)
                : custoDoProximoNivel(gravada.getVantagemConfig(), gravada, modo);
    }

    /** Modo de custo do jogo da ficha. */
    public ModoCustoVantagem modoDeCusto(Long fichaId) {
        return fichaRepository.findById(fichaId)
                .map(this::modoDeCustoDoJogo)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    private ModoCustoVantagem modoDeCustoDoJogo(Ficha ficha) {
        return partesDoJogoService.doJogo(ficha.getJogo().getId()).modoCustoVantagem();
    }

    private Integer custoDoProximoNivel(VantagemConfig config, FichaVantagem possuida, ModoCustoVantagem modo) {
        try {
            return comMinimo(config, formulaEvaluatorService.custoDoProximoNivel(config.getFormulaCusto(),
                    possuida != null ? possuida.getNivelAtual() : 0,
                    possuida != null ? possuida.getCustoPago() : 0, modo));
        } catch (RuntimeException e) {
            log.warn("Fórmula de custo inválida na vantagem '{}': {}", config.getNome(), e.getMessage());
            return null;
        }
    }

    // ==================== PRIVADOS ====================

    /** Vantagem comum nunca sai de graça. Título, desvantagem e insólita ficam como estão. */
    private static int comMinimo(VantagemConfig config, int custo) {
        return config.getTipoVantagem() == TipoVantagem.VANTAGEM ? Math.max(1, custo) : custo;
    }

    /** Comprada pelo jogador, e não concedida pelo Mestre nem pela classe ou raça. */
    static boolean comprada(FichaVantagem fichaVantagem) {
        return fichaVantagem.getOrigem() == OrigemVantagem.JOGADOR
                && !Boolean.TRUE.equals(fichaVantagem.getConcedidoPeloMestre());
    }

    /** A linha revogada, se houver. Recusa quando a ficha ainda tem a vantagem. */
    private Optional<FichaVantagem> linhaRevogada(Long fichaId, Long vantagemConfigId) {
        Optional<FichaVantagem> existente = fichaVantagemRepository.findIncluindoRevogada(fichaId, vantagemConfigId);
        if (existente.isPresent() && !existente.get().isDeleted()) {
            throw new ConflictException("A ficha já possui esta vantagem: " + vantagemConfigId);
        }
        return existente;
    }

    private int pontosDevolvidos(VantagemConfig config, int nivel) {
        return config.getTipoVantagem() == TipoVantagem.DESVANTAGEM && config.getPontosDevolvidos() != null
                ? config.getPontosDevolvidos() * nivel : 0;
    }

    /** Se o Mestre baixou a devolução, o nível seguinte devolve menos que o atual. */
    private boolean subirDeixaDevendo(FichaVantagem fichaVantagem, int saldo) {
        int antes = Objects.requireNonNullElse(fichaVantagem.getPontosDevolvidos(), 0);
        int depois = pontosDevolvidos(fichaVantagem.getVantagemConfig(), fichaVantagem.getNivelAtual() + 1);
        return depois < antes && saldo - antes + depois < 0;
    }

    private void exigirRascunho(Ficha ficha) {
        if (ficha.getStatus() != FichaStatus.RASCUNHO) {
            throw new BusinessException("Desvantagem só pode ser escolhida na criação");
        }
    }

    private boolean ehMestre(Ficha ficha) {
        return jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), getUsuarioAtual().getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    private FichaVantagem novaOuRestaurada(Optional<FichaVantagem> revogada, Ficha ficha, VantagemConfig config) {
        FichaVantagem fichaVantagem = revogada.orElseGet(() -> FichaVantagem.builder()
                .ficha(ficha)
                .vantagemConfig(config)
                .build());
        // Só o Mestre deixa linha revogada: a do jogador sai de vez
        if (revogada.isPresent()) {
            fichaVantagem.setRevogadaPeloMestre(true);
        }
        fichaVantagem.restore();
        fichaVantagem.setNivelAtual(1);
        fichaVantagem.setPontosDevolvidos(0);
        return fichaVantagem;
    }

    /**
     * Saldo de pontos de vantagem da ficha. Negativo quando já se gastou mais do que se tem.
     */
    private int saldoDeVantagem(Ficha ficha) {
        return pontosFichaService.calcularTotais(ficha).vantagem()
                - PontosFichaService.vantagensGastas(fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()));
    }

    /** NPC e companheiro não validam saldo: os modelos de dificuldade passam dos pontos do nível. */
    private void validarSaldo(Ficha ficha, int custo) {
        if (ficha.semSaldoDePontos() || custo <= 0) {
            return;
        }
        int faltam = custo - saldoDeVantagem(ficha);
        if (faltam > 0) {
            throw new BusinessException(FichaValidationService.faltam(faltam, "vantagem"));
        }
    }

    /**
     * Verifica os pré-requisitos polimórficos.
     *
     * <p>Regra:
     * <ul>
     *   <li>Pré-requisitos do <b>mesmo tipo</b> = OR (basta atender qualquer um do grupo)</li>
     *   <li>Pré-requisitos de <b>tipos diferentes</b> = AND (todos os grupos devem ser atendidos)</li>
     * </ul>
     */
    private void verificarPreRequisitosPolimorficos(Ficha ficha, String acao,
                                                    List<VantagemPreRequisito> preRequisitos) {
        List<String> motivos = motivosDePreRequisitos(ficha, avaliador.situacaoDe(ficha), preRequisitos);
        if (!motivos.isEmpty()) {
            throw new ValidationException("Pré-requisito não atendido para " + acao + ": "
                    + String.join("; ", motivos));
        }
    }

    /** Um motivo por tipo de pré-requisito que a ficha não atende. */
    private List<String> motivosDePreRequisitos(Ficha ficha, Situacao situacao,
                                                List<VantagemPreRequisito> preRequisitos) {
        Map<TipoPreRequisito, List<VantagemPreRequisito>> gruposPorTipo = preRequisitos.stream()
                .collect(Collectors.groupingBy(VantagemPreRequisito::getTipo,
                        () -> new EnumMap<>(TipoPreRequisito.class), Collectors.toList()));

        List<String> motivos = new ArrayList<>();
        gruposPorTipo.forEach((tipo, grupo) -> {
            if (grupo.stream().anyMatch(prereq -> avaliador.verificarPreRequisito(ficha, situacao, prereq))) {
                return;
            }
            List<VantagemPreRequisito> existentes = grupo.stream().filter(prereq -> !avaliador.excluido(prereq)).toList();
            boolean haviaExistente = !existentes.isEmpty();
            if (tipo == TipoPreRequisito.VANTAGEM) {
                existentes = existentes.stream()
                        .filter(prereq -> situacao.visao().get().ve(prereq.getRequisito().getId())).toList();
            }
            if (!haviaExistente) {
                motivos.add("Tem um requisito excluído pelo Mestre");
            } else if (existentes.isEmpty()) {
                motivos.add(AvaliadorRequisitosItem.REQUISITO_SECRETO);
            } else if (tipo == TipoPreRequisito.RACA) {
                motivos.add(motivoDeRaca(ficha, grupo));
            } else if (tipo == TipoPreRequisito.CLASSE) {
                motivos.add(motivoDeClasse(ficha, grupo));
            } else {
                motivos.add("Requer " + existentes.stream()
                        .map(prereq -> avaliador.descrever(ficha, situacao, prereq))
                        .collect(Collectors.joining(" ou ")));
            }
        });
        return motivos;
    }

    private String motivoDeRaca(Ficha ficha, List<VantagemPreRequisito> grupo) {
        return "Exclusiva da raça " + nomesDeRaca(grupo).stream().collect(Collectors.joining(" ou "))
                + (ficha.getRaca() == null ? " (raça ainda não escolhida)"
                        : " (a ficha é " + ficha.getRaca().getNome() + ")");
    }

    private String motivoDeClasse(Ficha ficha, List<VantagemPreRequisito> grupo) {
        return "Exclusiva da classe " + nomesDeClasse(grupo).stream().collect(Collectors.joining(" ou "))
                + (ficha.getClasse() == null ? " (classe ainda não escolhida)"
                        : " (a ficha é " + ficha.getClasse().getNome() + ")");
    }

    private List<String> nomesDeRaca(List<VantagemPreRequisito> preRequisitos) {
        return preRequisitos.stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.RACA && !avaliador.excluido(p))
                .map(p -> p.getRaca().getNome())
                .toList();
    }

    private List<String> nomesDeClasse(List<VantagemPreRequisito> preRequisitos) {
        return preRequisitos.stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.CLASSE && !avaliador.excluido(p))
                .map(p -> p.getClasse().getNome())
                .toList();
    }

    private void verificarAcessoLeitura(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return;
        }

        // NPCs só são visíveis para o Mestre
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só são acessíveis pelo Mestre.");
        }

        if (!usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
    }

    private void exigirMestreEmCompanheiro(Ficha ficha) {
        if (ficha.ehCompanheiro() && !ehMestre(ficha)) {
            throw new ForbiddenException("Só o Mestre muda os números de um companheiro.");
        }
    }

    private void verificarAcessoMestre(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre pode realizar esta operação.");
        }
    }

    private void verificarAcessoEscrita(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return;
        }

        // NPCs só podem ser modificados pelo Mestre
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só podem ser modificados pelo Mestre.");
        }

        if (!usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você só pode modificar suas próprias fichas.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
        FichaVidaService.exigirAbertaParaJogador(ficha, false);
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
