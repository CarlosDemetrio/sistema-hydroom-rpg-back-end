package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.stream.Collectors;
import java.util.Set;
import java.util.LinkedHashSet;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AvancarRodadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AvancoRodadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CondicoesDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaCondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ResultadoCondicaoEmLoteResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.FichaCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAcaoSessaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaCondicaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Aplica, retira e faz passar o tempo das condições. Toda gravação trava a ficha antes de ler; com
 * várias fichas, trava todas em ordem crescente de id antes de ler regras, condição e duração.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaCondicaoService {

    private static final int ACUMULOS_MAXIMOS = 10;
    private static final int DIAS_DE_MEMORIA_DAS_ACOES = 30;
    private static final List<FichaStatus> EM_JOGO = CondicoesDaFicha.EM_JOGO;

    private final ItensQueDao itensQueDao;
    private final FichaCondicaoRepository fichaCondicaoRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final FichaRepository fichaRepository;
    private final FichaAcaoSessaoRepository acaoRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final NomesDosAlvos nomesDosAlvos;
    private final CondicoesDaFicha condicoesDaFicha;
    private final FichaVidaService fichaVidaService;
    private final FichaService fichaService;
    private final Eventos eventos;
    private final EntityManager entityManager;

    public List<FichaCondicaoResponse> listar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId).orElseThrow(() -> fichaNaoEncontrada(fichaId));
        fichaVidaService.verificarAcessoLeitura(ficha);
        Long jogoId = ficha.getJogo().getId();
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        Usuario usuario = usuarioAtual();
        return condicoesDaFicha.daFicha(ficha, partes, ehMestre(jogoId, usuario),
                usuario.getId().equals(ficha.getJogadorId()));
    }

    @Transactional
    public FichaCondicaoResponse aplicar(Long fichaId, AplicarCondicaoRequest request) {
        Ficha ficha = travar(fichaId);
        fichaVidaService.verificarAcessoEscrita(ficha);
        Long jogoId = ficha.getJogo().getId();
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONDICOES);
        CondicaoConfig condicao = condicaoDoJogo(request.condicaoId(), jogoId);
        Usuario usuario = usuarioAtual();
        boolean mestre = ehMestre(jogoId, usuario);
        if (!mestre && !condicao.getJogadorPodeAplicar()) {
            throw new ForbiddenException(ValidationMessages.Condicao.SO_MESTRE_APLICA);
        }
        exigirEmJogo(ficha);
        FichaCondicao aplicada = gravar(ficha, condicao,
                duracao(condicao, request.duracaoTipo(), request.rodadas()), usuario);
        mudou(ficha, "aplicou " + condicao.getNome());
        List<String> pelosItens = itensQueDao.condicoes(fichaId).stream()
                .filter(c -> c.condicao().getId().equals(condicao.getId()))
                .flatMap(c -> c.itens().stream())
                .toList();
        return condicoesDaFicha.responder(aplicada, partesDoJogoService.doJogo(jogoId),
                nomesDosAlvos.doJogo(jogoId), mestre, usuario.getId().equals(ficha.getJogadorId()), true, pelosItens);
    }

    @Transactional
    public void retirar(Long fichaId, Long fichaCondicaoId) {
        ItensQueDao.recusarSeVemDoItem(fichaCondicaoId);
        Ficha ficha = travar(fichaId);
        fichaVidaService.verificarAcessoEscrita(ficha);
        Long jogoId = ficha.getJogo().getId();
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONDICOES);
        FichaCondicao aplicada = fichaCondicaoRepository.daFicha(fichaId).stream()
                .filter(c -> c.getId().equals(fichaCondicaoId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Condição não encontrada: " + fichaCondicaoId));
        boolean mestre = ehMestre(jogoId, usuarioAtual());
        if (!mestre && !aplicada.getCondicao().getJogadorPodeAplicar()) {
            throw new ForbiddenException(ValidationMessages.Condicao.SO_MESTRE_RETIRA);
        }
        // Os números de quem morreu ou foi abandonado estão congelados: o Mestre retira sem recalcular
        boolean encerrada = ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA;
        if (!mestre || !encerrada) {
            exigirEmJogo(ficha);
        }
        aplicada.delete();
        fichaCondicaoRepository.saveAndFlush(aplicada);
        if (!encerrada) {
            fichaService.recalcularFicha(fichaId);
        }
        mudou(ficha, "retirou " + aplicada.getCondicao().getNome());
    }

    /** As de todos os personagens em jogo, numa consulta só. */
    public List<CondicoesDaFichaResponse> ativas(Long jogoId) {
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        if (!partes.ligada(ParteDoJogo.CONDICOES)) {
            return List.of();
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(jogoId);
        Map<Long, List<FichaCondicao>> postas = new LinkedHashMap<>();
        fichaCondicaoRepository.doJogo(jogoId, EM_JOGO).forEach(c -> postas
                .computeIfAbsent(c.getFicha().getId(), id -> new ArrayList<>())
                .add(c));
        Map<Long, List<ItensQueDao.Condicao>> dosItens = itensQueDao.condicoesDoJogo(jogoId, EM_JOGO);
        Set<Long> fichas = new LinkedHashSet<>(postas.keySet());
        fichas.addAll(dosItens.keySet());
        return fichas.stream()
                .map(id -> new CondicoesDaFichaResponse(id, condicoesDaFicha.juntar(
                        postas.getOrDefault(id, List.of()), dosItens.getOrDefault(id, List.of()),
                        partes, nomes, true, false, true)))
                .toList();
    }

    @Transactional
    public List<ResultadoCondicaoEmLoteResponse> aplicarEmLote(Long jogoId, AplicarCondicaoEmLoteRequest request) {
        List<Long> pedidas = emOrdem(request.fichaIds());
        Map<Long, Ficha> travadas = travarDoJogo(pedidas, jogoId);
        // Só depois das travas: quem editou a condição ou desligou a parte já terminou
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONDICOES);
        CondicaoConfig condicao = condicaoDoJogo(request.condicaoId(), jogoId);
        Duracao duracao = duracao(condicao, request.duracaoTipo(), request.rodadas());
        Usuario usuario = usuarioAtual();
        List<ResultadoCondicaoEmLoteResponse> resultados = new ArrayList<>();
        for (Long fichaId : pedidas) {
            Ficha ficha = travadas.get(fichaId);
            if (ficha == null) {
                resultados.add(new ResultadoCondicaoEmLoteResponse(fichaId, ValidationMessages.Condicao.FICHA_DE_OUTRO_JOGO));
                continue;
            }
            if (!EM_JOGO.contains(ficha.getStatus())) {
                resultados.add(new ResultadoCondicaoEmLoteResponse(fichaId, ValidationMessages.Condicao.SO_EM_JOGO));
                continue;
            }
            gravar(ficha, condicao, duracao, usuario);
            mudou(ficha, "aplicou " + condicao.getNome());
            resultados.add(new ResultadoCondicaoEmLoteResponse(fichaId, null));
        }
        return resultados;
    }

    /** Cada condição de rodadas perde uma. O dano é só avisado: a vida atual não muda. */
    @Transactional
    public List<AvancoRodadaResponse> avancarRodada(Long jogoId, AvancarRodadaRequest request) {
        List<Long> pedidas = emOrdem(request.fichaIds());
        Map<Long, Ficha> travadas = travarDoJogo(pedidas, jogoId);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONDICOES);
        List<AvancoRodadaResponse> resultados = new ArrayList<>();
        for (Long fichaId : pedidas) {
            Ficha ficha = travadas.get(fichaId);
            resultados.add(ficha != null
                    ? avancar(ficha, request.acaoId())
                    : new AvancoRodadaResponse(fichaId, List.of(), List.of()));
        }
        return resultados;
    }

    private AvancoRodadaResponse avancar(Ficha ficha, String acaoId) {
        Long fichaId = ficha.getId();
        List<String> sairam = new ArrayList<>();
        List<String> avisos = new ArrayList<>();
        // ':' não entra em id de ação da sessão: nenhuma se passa por um toque de rodada
        String toque = acaoId + ":" + fichaId;
        // Com a ficha travada: o toque repetido só lê depois que o primeiro gravou
        if (!EM_JOGO.contains(ficha.getStatus()) || entityManager.find(FichaAcaoSessao.class, toque) != null) {
            return new AvancoRodadaResponse(fichaId, sairam, avisos);
        }
        acaoRepository.apagarAntigas(fichaId,
                LocalDateTime.now().minusDays(DIAS_DE_MEMORIA_DAS_ACOES), List.of(toque));
        entityManager.persist(FichaAcaoSessao.builder().id(toque).fichaId(fichaId).build());
        boolean passou = false;
        List<FichaCondicao> postas = fichaCondicaoRepository.daFicha(fichaId);
        Set<Long> jaPostas = postas.stream().map(c -> c.getCondicao().getId()).collect(Collectors.toSet());
        // A do item não conta rodada: só avisa o dano dela, uma vez
        itensQueDao.condicoes(fichaId).stream()
                .map(ItensQueDao.Condicao::condicao)
                .filter(c -> !jaPostas.contains(c.getId()))
                .forEach(c -> {
                    if (c.getDanoPorRodada() != null && c.getDanoPorRodada() > 0) {
                        avisos.add(c.getNome() + ": " + c.getDanoPorRodada() + " de dano");
                    }
                });
        for (FichaCondicao c : postas) {
            Integer dano = c.getCondicao().getDanoPorRodada();
            if (dano != null && dano > 0) {
                avisos.add(c.getCondicao().getNome() + ": " + dano * c.getAcumulos() + " de dano");
            }
            if (c.getDuracaoTipo() == DuracaoCondicao.RODADAS) {
                passou = true;
                c.setRodadasRestantes(c.getRodadasRestantes() - 1);
                if (c.getRodadasRestantes() <= 0) {
                    c.delete();
                    sairam.add(c.getCondicao().getNome());
                }
            }
        }
        entityManager.flush();
        if (!sairam.isEmpty()) {
            fichaService.recalcularFicha(fichaId);
        }
        if (passou) {
            mudou(ficha, "avançou a rodada");
        }
        return new AvancoRodadaResponse(fichaId, sairam, avisos);
    }

    private FichaCondicao gravar(Ficha ficha, CondicaoConfig condicao, Duracao duracao, Usuario usuario) {
        FichaCondicao atual = fichaCondicaoRepository.daFicha(ficha.getId()).stream()
                .filter(c -> c.getCondicao().getId().equals(condicao.getId()))
                .findFirst().orElse(null);
        if (atual == null) {
            atual = FichaCondicao.builder().ficha(ficha).condicao(condicao).acumulos(1).build();
            duracao.em(atual);
        } else if (!condicao.getAcumula()) {
            duracao.em(atual);
        } else {
            atual.setAcumulos(Math.min(ACUMULOS_MAXIMOS, atual.getAcumulos() + 1));
            if (duracao.duraMaisQue(atual)) {
                duracao.em(atual);
            }
        }
        String nome = Objects.requireNonNullElse(usuario.getNome(), "");
        atual.setAplicadaPor(nome.length() > 100 ? nome.substring(0, 100) : nome);
        FichaCondicao salva = fichaCondicaoRepository.saveAndFlush(atual);
        fichaService.recalcularFicha(ficha.getId());
        return salva;
    }

    private record Duracao(DuracaoCondicao tipo, Integer rodadas) {
        void em(FichaCondicao c) {
            c.setDuracaoTipo(tipo);
            c.setRodadasRestantes(rodadas);
        }

        boolean duraMaisQue(FichaCondicao c) {
            return tipo != c.getDuracaoTipo()
                    ? tipo.compareTo(c.getDuracaoTipo()) > 0
                    : tipo == DuracaoCondicao.RODADAS && rodadas > c.getRodadasRestantes();
        }
    }

    private static Duracao duracao(CondicaoConfig condicao, DuracaoCondicao pedida, Integer rodadas) {
        DuracaoCondicao tipo = pedida != null ? pedida : condicao.getDuracaoTipo();
        if (tipo != DuracaoCondicao.RODADAS) {
            return new Duracao(tipo, null);
        }
        Integer quantas = rodadas != null ? rodadas : condicao.getDuracaoRodadas();
        if (quantas == null || quantas < 1 || quantas > 99) {
            throw new BusinessException(ValidationMessages.Condicao.RODADAS_OBRIGATORIAS);
        }
        return new Duracao(tipo, quantas);
    }

    private static List<Long> emOrdem(List<Long> ids) {
        return ids.stream().distinct().sorted().toList();
    }

    /** Trava, em ordem de id, todas as pedidas que são do jogo. */
    private Map<Long, Ficha> travarDoJogo(List<Long> emOrdem, Long jogoId) {
        Map<Long, Ficha> travadas = new LinkedHashMap<>();
        for (Long fichaId : emOrdem) {
            if (fichaRepository.findJogoIdById(fichaId).filter(jogoId::equals).isPresent()) {
                travadas.put(fichaId, travar(fichaId));
            }
        }
        return travadas;
    }

    private Ficha travar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId).orElseThrow(() -> fichaNaoEncontrada(fichaId));
        // Se a ficha já estava carregada, a trava não a atualiza: relê antes de conferir e calcular
        entityManager.refresh(ficha);
        return ficha;
    }

    /** Trava a condição: chamar só com as fichas já travadas. */
    private CondicaoConfig condicaoDoJogo(Long condicaoId, Long jogoId) {
        return condicaoRepository.travarParaAplicar(condicaoId)
                .filter(c -> !c.isDeleted() && c.getJogo().getId().equals(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("Condição não encontrada: " + condicaoId));
    }

    private static void exigirEmJogo(Ficha ficha) {
        if (!EM_JOGO.contains(ficha.getStatus())) {
            throw new BusinessException(ValidationMessages.Condicao.SO_EM_JOGO);
        }
    }

    private void mudou(Ficha ficha, String oQue) {
        eventos.ficha(ficha, Parte.ESTADO, oQue);
    }

    private static ResourceNotFoundException fichaNaoEncontrada(Long fichaId) {
        return new ResourceNotFoundException("Ficha não encontrada: " + fichaId);
    }

    private boolean ehMestre(Long jogoId, Usuario usuario) {
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(jogoId, usuario.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    private Usuario usuarioAtual() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        return usuarioRepository.findByEmail(autenticacao.getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não encontrado."));
    }
}
