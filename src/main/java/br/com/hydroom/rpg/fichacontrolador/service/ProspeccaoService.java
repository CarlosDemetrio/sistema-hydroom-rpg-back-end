package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.GanharComVinteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaProspeccaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ProspeccaoGanhoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.FichaProspeccaoGanho;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaProspeccaoGanhoRepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UsarProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ProspeccaoUsoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaProspeccao;
import br.com.hydroom.rpg.fichacontrolador.model.ProspeccaoUso;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ProspeccaoUsoStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaProspeccaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ProspeccaoUsoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service responsável pela semântica de uso de dados de prospecção.
 *
 * <p>Fluxo principal:</p>
 * <ol>
 *   <li>Jogador usa dado → status PENDENTE, quantidade decrementada</li>
 *   <li>Mestre confirma → status CONFIRMADO (quantidade inalterada)</li>
 *   <li>Mestre reverte → status REVERTIDO, quantidade restaurada</li>
 * </ol>
 *
 * <p>O Mestre também pode conceder dados diretamente (sem registro de uso).</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProspeccaoService {

    private final FichaRepository fichaRepository;
    private final FichaProspeccaoRepository fichaProspeccaoRepository;
    private final ProspeccaoUsoRepository prospeccaoUsoRepository;
    private final DadoProspeccaoConfigRepository dadoProspeccaoConfigRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final FichaResumoService fichaResumoService;
    private final Eventos eventos;
    private final PartesDoJogoService partesDoJogoService;
    private final FichaVidaService fichaVidaService;
    private final FichaProspeccaoGanhoRepository ganhoRepository;
    private final SaldoDaSessao saldoDaSessao;
    private final RenascimentoRegra renascimentoRegra;
    private final EntityManager entityManager;

    /**
     * Registra o uso de um dado de prospecção.
     *
     * <p>Decrementa a quantidade disponível e cria um registro com status PENDENTE.
     * O Mestre pode usar o dado de qualquer ficha; o Jogador apenas da própria ficha.</p>
     */
    @Transactional
    public ProspeccaoUsoResponse usar(Long fichaId, UsarProspeccaoRequest request) {
        Ficha ficha = travar(fichaId);
        Long jogoId = ficha.getJogo().getId();
        boolean mestre = verificarDonoOuMestre(ficha,
                "Acesso negado: você só pode usar dados de prospecção das suas próprias fichas.");
        FichaVidaService.exigirAbertaParaJogador(ficha, mestre);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.PROSPECCAO);

        Long dadoId = request.dadoProspeccaoConfigId();
        boolean anulaErro = Boolean.TRUE.equals(request.anulaErro());
        if (anulaErro) {
            partesDoJogoService.exigir(jogoId, ParteDoJogo.RENASCIMENTO);
            conferirAnulacao(ficha, dadoId);
        }

        SaldoDaSessao.Sessao sessao = saldoDaSessao.daFicha(jogoId, fichaId);
        boolean daSessao = sessao.de(fichaId, dadoId).daSessao() > 0;
        FichaProspeccao fichaProspeccao = daSessao
                ? linha(ficha, dado(ficha, dadoId))
                : fichaProspeccaoRepository.findByFichaIdAndDadoProspeccaoConfigId(fichaId, dadoId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Prospecção não encontrada para ficha " + fichaId + " e dado " + dadoId));

        // O da sessão sai primeiro; o que o Mestre deu à mão fica para depois
        if (!daSessao) {
            if (fichaProspeccao.getQuantidade() <= 0) {
                throw new ValidationException("Quantidade insuficiente de dados de prospecção para usar.");
            }
            fichaProspeccao.setQuantidade(fichaProspeccao.getQuantidade() - 1);
            fichaProspeccaoRepository.save(fichaProspeccao);
        }

        ProspeccaoUso uso = prospeccaoUsoRepository.save(ProspeccaoUso.builder()
                .fichaProspeccao(fichaProspeccao)
                .status(ProspeccaoUsoStatus.PENDENTE)
                .sessao(daSessao ? sessao.atual() : null)
                .anulaErro(anulaErro)
                .motivo(semSobras(request.motivo()))
                .build());

        log.info("Dado de prospecção usado: fichaId={}, dadoId={}, usoId={}", fichaId, dadoId, uso.getId());

        eventos.ficha(ficha, Parte.PROSPECCAO, anulaErro
                ? "gastou 1 " + fichaProspeccao.getDadoProspeccaoConfig().getNome() + " para anular um erro crítico"
                : "usou um dado de prospecção");
        return toResponse(uso, ficha, sessao.corte(), nomesDosDados(jogoId));
    }

    private void conferirAnulacao(Ficha ficha, Long dadoId) {
        if (Objects.requireNonNullElse(ficha.getAscensoes(), 0) == 0) {
            throw new BusinessException("Só quem ascendeu anula um erro crítico.");
        }
        RenascimentoRegra.Etapa etapa = etapaAtual(ficha, renascimentoRegra.doJogo(ficha.getJogo().getId()));
        if (etapa == null || etapa.dado() == null) {
            throw new BusinessException("Esta etapa não dá prospecção.");
        }
        if (!etapa.dado().id().equals(dadoId)) {
            throw new BusinessException("Para anular o erro, use o " + etapa.dado().nome() + ".");
        }
    }

    // ==================== O 20 E A SESSÃO ====================

    /** Lista da ficha: o que o Mestre deu à mão mais o que ainda vale da sessão. */
    public List<FichaProspeccaoResponse> listar(Long fichaId) {
        // Confere o acesso; com a parte desligada vem vazia e nada mais entra
        List<FichaProspeccao> linhas = fichaVidaService.listarProspeccoes(fichaId);
        Ficha ficha = buscarFicha(fichaId);
        Long jogoId = ficha.getJogo().getId();
        if (!partesDoJogoService.ligada(jogoId, ParteDoJogo.PROSPECCAO)) {
            return List.of();
        }
        SaldoDaSessao.Sessao sessao = saldoDaSessao.daFicha(jogoId, fichaId);
        Long daEtapa = null;
        Integer maximo = null;
        if (partesDoJogoService.ligada(jogoId, ParteDoJogo.RENASCIMENTO)) {
            RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(jogoId);
            RenascimentoRegra.Etapa etapa = etapaAtual(ficha, escada);
            if (escada.ganhaCom20() && etapa != null && etapa.dado() != null && etapa.maximo() > 0) {
                daEtapa = etapa.dado().id();
                maximo = etapa.maximo();
            }
        }
        Map<Long, Integer> doMestre = new HashMap<>();
        linhas.forEach(p -> doMestre.put(p.getDadoProspeccaoConfig().getId(), p.getQuantidade()));
        List<FichaProspeccaoResponse> resposta = new ArrayList<>();
        for (DadoProspeccaoConfig dado : dadoProspeccaoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId)) {
            SaldoDaSessao.Saldo saldo = sessao.de(fichaId, dado.getId());
            boolean atual = dado.getId().equals(daEtapa);
            if (!doMestre.containsKey(dado.getId()) && !atual && saldo.daSessao() == 0
                    && saldo.ganhasNaSessao() == 0) {
                continue;
            }
            resposta.add(new FichaProspeccaoResponse(dado.getId(), dado.getNome(), dado.getNumeroFaces(),
                    doMestre.getOrDefault(dado.getId(), 0) + saldo.daSessao(), saldo.daSessao(),
                    saldo.ganhasNaSessao(), atual ? maximo : null));
        }
        return resposta;
    }

    @Transactional
    public List<FichaProspeccaoResponse> ganharComVinte(Long fichaId, GanharComVinteRequest request) {
        Ficha ficha = travar(fichaId);
        Long jogoId = ficha.getJogo().getId();
        verificarDonoOuMestre(ficha, "Acesso negado: você só ganha prospecção nas suas próprias fichas.");
        partesDoJogoService.exigir(jogoId, ParteDoJogo.PROSPECCAO);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.RENASCIMENTO);

        var repetido = ganhoRepository.findByChave(request.chave());
        if (repetido.isPresent()) {
            if (!repetido.get().getFicha().getId().equals(fichaId)) {
                throw new BusinessException("Essa chave já foi usada em outra ficha.");
            }
            return listar(fichaId);
        }
        if (ficha.ehCompanheiro()) {
            throw new BusinessException("Um companheiro acompanha o dono e não renasce.");
        }
        if (Objects.requireNonNullElse(ficha.getRenascimentos(), 0) == 0) {
            throw new BusinessException("Só quem renasceu ganha prospecção com o 20.");
        }
        if (ficha.getStatus() == FichaStatus.RASCUNHO) {
            throw new BusinessException("Este personagem ainda é rascunho.");
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new BusinessException("Esta ficha está encerrada.");
        }
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(jogoId);
        if (!escada.ganhaCom20()) {
            throw new BusinessException("Neste jogo o 20 não dá prospecção.");
        }
        RenascimentoRegra.Etapa etapa = etapaAtual(ficha, escada);
        if (etapa == null || etapa.dado() == null || etapa.maximo() == 0) {
            throw new BusinessException("Esta etapa não dá prospecção.");
        }
        SaldoDaSessao.Sessao sessao = saldoDaSessao.daFicha(jogoId, fichaId);
        if (sessao.de(fichaId, etapa.dado().id()).ganhasNaSessao() >= etapa.maximo()) {
            throw new BusinessException("Você já ganhou as " + etapa.maximo() + " desta sessão.");
        }
        ganhoRepository.saveAndFlush(FichaProspeccaoGanho.builder()
                .ficha(ficha)
                .dadoProspeccaoConfig(dado(ficha, etapa.dado().id()))
                .sessao(sessao.atual())
                .chave(request.chave())
                .build());
        eventos.ficha(ficha, Parte.PROSPECCAO, "tirou 20 e ganhou 1 " + etapa.dado().nome());
        return listar(fichaId);
    }

    /** Os ganhos da sessão atual, para desfazer um toque errado. */
    public List<ProspeccaoGanhoResponse> listarGanhos(Long fichaId) {
        Ficha ficha = buscarFicha(fichaId);
        Long jogoId = ficha.getJogo().getId();
        verificarDonoOuMestre(ficha, "Acesso negado: você não tem permissão para ver os ganhos desta ficha.");
        if (!partesDoJogoService.ligada(jogoId, ParteDoJogo.PROSPECCAO)
                || !partesDoJogoService.ligada(jogoId, ParteDoJogo.RENASCIMENTO)) {
            return List.of();
        }
        return ganhoRepository.daFicha(fichaId, saldoDaSessao.atual(jogoId)).stream()
                .map(g -> new ProspeccaoGanhoResponse(g.getId(), g.getDadoProspeccaoConfig().getNome(),
                        g.getCreatedAt(), Boolean.TRUE.equals(g.getDesfeito())))
                .toList();
    }

    @Transactional
    public List<FichaProspeccaoResponse> desfazerGanho(Long fichaId, Long ganhoId) {
        Ficha ficha = travar(fichaId);
        Long jogoId = ficha.getJogo().getId();
        boolean mestre = verificarDonoOuMestre(ficha, "Acesso negado: você só desfaz ganhos das suas próprias fichas.");
        FichaVidaService.exigirAbertaParaJogador(ficha, mestre);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.PROSPECCAO);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.RENASCIMENTO);
        FichaProspeccaoGanho ganho = ganhoRepository.findById(ganhoId)
                .filter(g -> g.getFicha().getId().equals(fichaId))
                .orElseThrow(() -> new ResourceNotFoundException("Ganho não encontrado: " + ganhoId));
        if (Boolean.TRUE.equals(ganho.getDesfeito())) {
            return listar(fichaId);
        }
        SaldoDaSessao.Sessao sessao = saldoDaSessao.daFicha(jogoId, fichaId);
        if (ganho.getSessao() < sessao.corte()) {
            throw new BusinessException("Essa sessão já acabou.");
        }
        if (sessao.de(fichaId, ganho.getDadoProspeccaoConfig().getId()).daSessao() == 0) {
            throw new BusinessException("Esse dado já foi usado. O Mestre precisa devolver o uso antes.");
        }
        ganho.setDesfeito(true);
        ganhoRepository.saveAndFlush(ganho);
        eventos.ficha(ficha, Parte.PROSPECCAO, "desfez um 20");
        return listar(fichaId);
    }

    private static RenascimentoRegra.Etapa etapaAtual(Ficha ficha, RenascimentoRegra.Escada escada) {
        return RenascimentoRegra.etapa(escada.renascimento(),
                Objects.requireNonNullElse(ficha.getRenascimentos(), 0));
    }

    /**
     * Reverte um uso de prospecção com status PENDENTE.
     *
     * <p>Restaura a quantidade da FichaProspeccao. Apenas o Mestre pode reverter.</p>
     */
    @Transactional
    public ProspeccaoUsoResponse reverter(Long fichaId, Long usoId) {
        travar(fichaId);
        ProspeccaoUso uso = buscarUso(usoId);
        Ficha ficha = uso.getFichaProspeccao().getFicha();

        verificarUsoPertencenteAFicha(uso, fichaId);
        verificarAcessoMestre(ficha);
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.PROSPECCAO);

        if (uso.getStatus() != ProspeccaoUsoStatus.PENDENTE) {
            throw new ValidationException(
                    "Não é possível reverter um uso já " + uso.getStatus().name().toLowerCase(java.util.Locale.ROOT) + ". Só usos pendentes podem ser revertidos.");
        }

        uso.setStatus(ProspeccaoUsoStatus.REVERTIDO);
        prospeccaoUsoRepository.save(uso);

        // Dado da sessão volta pela conta (e não volta se ela acabou); o do Mestre volta para a quantidade
        if (uso.getSessao() == null) {
            FichaProspeccao fichaProspeccao = uso.getFichaProspeccao();
            fichaProspeccao.setQuantidade(fichaProspeccao.getQuantidade() + 1);
            fichaProspeccaoRepository.save(fichaProspeccao);
        }

        log.info("Uso de prospecção revertido: usoId={}, fichaId={}", usoId, fichaId);

        eventos.ficha(ficha, Parte.PROSPECCAO, "desfez o uso de um dado de prospecção");
        return toResponse(uso, ficha, saldoDaSessao.corte(ficha.getJogo().getId()),
                nomesDosDados(ficha.getJogo().getId()));
    }

    /**
     * Confirma um uso de prospecção com status PENDENTE.
     *
     * <p>Não altera a quantidade. Apenas o Mestre pode confirmar.</p>
     */
    @Transactional
    public ProspeccaoUsoResponse confirmar(Long fichaId, Long usoId) {
        travar(fichaId);
        ProspeccaoUso uso = buscarUso(usoId);
        Ficha ficha = uso.getFichaProspeccao().getFicha();

        verificarUsoPertencenteAFicha(uso, fichaId);
        verificarAcessoMestre(ficha);
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.PROSPECCAO);

        if (uso.getStatus() != ProspeccaoUsoStatus.PENDENTE) {
            throw new ValidationException(
                    "Não é possível confirmar um uso já " + uso.getStatus().name().toLowerCase(java.util.Locale.ROOT) + ". Só usos pendentes podem ser confirmados.");
        }

        uso.setStatus(ProspeccaoUsoStatus.CONFIRMADO);
        prospeccaoUsoRepository.save(uso);

        log.info("Uso de prospecção confirmado: usoId={}, fichaId={}", usoId, fichaId);

        eventos.ficha(ficha, Parte.PROSPECCAO, "confirmou o uso de um dado de prospecção");
        return toResponse(uso, ficha, saldoDaSessao.corte(ficha.getJogo().getId()),
                nomesDosDados(ficha.getJogo().getId()));
    }

    /**
     * Concede dados de prospecção a uma ficha.
     *
     * <p>Se não existir registro, cria com quantidade=0 e então incrementa.
     * Apenas o Mestre pode conceder.</p>
     */
    @Transactional
    public FichaResumoResponse conceder(Long fichaId, ConcederProspeccaoRequest request) {
        Ficha ficha = travar(fichaId);
        verificarAcessoMestre(ficha);
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.PROSPECCAO);

        DadoProspeccaoConfig dadoConfig = dadoProspeccaoConfigRepository.findById(request.dadoProspeccaoConfigId())
                .filter(doJogo(ficha.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Dado de prospecção não encontrado: " + request.dadoProspeccaoConfigId()));

        FichaProspeccao fichaProspeccao = linha(ficha, dadoConfig);

        fichaProspeccao.setQuantidade(fichaProspeccao.getQuantidade() + request.quantidade());
        fichaProspeccaoRepository.save(fichaProspeccao);

        log.info("Prospecção concedida: fichaId={}, dadoId={}, quantidade={}",
                fichaId, request.dadoProspeccaoConfigId(), request.quantidade());

        eventos.ficha(ficha, Parte.PROSPECCAO, "deu " + request.quantidade() + (request.quantidade() == 1 ? " dado" : " dados") + " de prospecção");
        return fichaResumoService.getResumo(fichaId);
    }

    /**
     * Lista todos os usos de prospecção de uma ficha.
     *
     * <p>Mestre vê todos os usos; Jogador vê apenas os usos da própria ficha.</p>
     */
    public List<ProspeccaoUsoResponse> listarUsos(Long fichaId) {
        Ficha ficha = buscarFicha(fichaId);
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (!isMestre && !usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para ver os usos desta ficha.");
        }
        if (!isMestre) {
            authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
        }

        if (!partesDoJogoService.ligada(jogoId, ParteDoJogo.PROSPECCAO)) {
            return List.of();
        }

        long corte = saldoDaSessao.corte(jogoId);
        Map<Long, String> nomes = nomesDosDados(jogoId);
        return prospeccaoUsoRepository.findByFichaProspeccaoFichaId(fichaId)
                .stream()
                .map(uso -> toResponse(uso, ficha, corte, nomes))
                .toList();
    }

    /**
     * Lista todos os usos PENDENTES de prospecção de um jogo.
     * Apenas o Mestre pode acessar.
     */
    public List<ProspeccaoUsoResponse> listarPendentesJogo(Long jogoId) {
        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre pode listar usos pendentes do jogo.");
        }

        if (!partesDoJogoService.ligada(jogoId, ParteDoJogo.PROSPECCAO)) {
            return List.of();
        }

        long corte = saldoDaSessao.corte(jogoId);
        Map<Long, String> nomes = nomesDosDados(jogoId);
        return prospeccaoUsoRepository
                .findByFichaProspeccaoFichaJogoIdAndStatus(jogoId, ProspeccaoUsoStatus.PENDENTE)
                .stream()
                .map(uso -> toResponse(uso, uso.getFichaProspeccao().getFicha(), corte, nomes))
                .toList();
    }

    private Map<Long, String> nomesDosDados(Long jogoId) {
        Map<Long, String> nomes = new HashMap<>();
        dadoProspeccaoConfigRepository.nomesComApagados(jogoId)
                .forEach(linha -> nomes.put(((Number) linha[0]).longValue(), (String) linha[1]));
        return nomes;
    }

    /** Do dado só se lê o id: carregar um apagado quebraria a lista. */
    private ProspeccaoUsoResponse toResponse(ProspeccaoUso uso, Ficha ficha, long corte, Map<Long, String> nomes) {
        FichaProspeccao fp = uso.getFichaProspeccao();
        DadoProspeccaoConfig dado = fp.getDadoProspeccaoConfig();
        return new ProspeccaoUsoResponse(
                uso.getId(),
                dado != null ? nomes.get(dado.getId()) : null,
                dado != null ? dado.getId() : null,
                ficha.getId(),
                ficha.getNome(),
                uso.getStatus(),
                uso.getCreatedAt(),
                Boolean.TRUE.equals(uso.getAnulaErro()),
                uso.getStatus() == ProspeccaoUsoStatus.PENDENTE
                        && (uso.getSessao() == null || uso.getSessao() >= corte),
                uso.getMotivo()
        );
    }

    private Ficha buscarFicha(Long fichaId) {
        return fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    /** A trava vem antes de qualquer outra leitura: dois toques juntos gastam dois, ou um é recusado. */
    private Ficha travar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        entityManager.refresh(ficha);
        return ficha;
    }

    private DadoProspeccaoConfig dado(Ficha ficha, Long dadoId) {
        return dadoProspeccaoConfigRepository.findById(dadoId)
                .filter(doJogo(ficha.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Dado de prospecção não encontrado: " + dadoId));
    }

    /** A linha do dado na ficha, criada zerada se faltar. */
    private FichaProspeccao linha(Ficha ficha, DadoProspeccaoConfig dado) {
        return fichaProspeccaoRepository
                .findByFichaIdAndDadoProspeccaoConfigId(ficha.getId(), dado.getId())
                .orElseGet(() -> fichaProspeccaoRepository.save(FichaProspeccao.builder()
                        .ficha(ficha)
                        .dadoProspeccaoConfig(dado)
                        .quantidade(0)
                        .build()));
    }

    private static String semSobras(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    /** Dono que participa, ou Mestre (e diz se é o Mestre). NPC não tem dono: só o Mestre. */
    private boolean verificarDonoOuMestre(Ficha ficha, String recusa) {
        Usuario usuario = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();
        if (jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuario.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            return true;
        }
        if (!usuario.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException(recusa);
        }
        authorizationService.exigirParticipacao(jogoId, usuario.getId());
        return false;
    }

    private ProspeccaoUso buscarUso(Long usoId) {
        return prospeccaoUsoRepository.findById(usoId)
                .orElseThrow(() -> new ResourceNotFoundException("Uso de prospecção não encontrado: " + usoId));
    }

    private void verificarUsoPertencenteAFicha(ProspeccaoUso uso, Long fichaId) {
        Long fichaDoUso = uso.getFichaProspeccao().getFicha().getId();
        if (!fichaDoUso.equals(fichaId)) {
            throw new ResourceNotFoundException("Uso " + uso.getId() + " não pertence à ficha " + fichaId);
        }
    }

    private void verificarAcessoMestre(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre pode executar esta operação de prospecção.");
        }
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
