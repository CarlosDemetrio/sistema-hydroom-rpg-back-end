package br.com.hydroom.rpg.fichacontrolador.service.mesa;

import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.EstadoDaMesaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoJogadorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoMestreResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaDoJogadorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaDoMestreResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaSoTotalResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadasResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaAnteriorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.ChamadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.PedidoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPedido;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPedidoResposta;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SituacaoDaChamada;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPedidoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPedidoRespostaRepository;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.DanoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.MesaDano;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAcaoSessaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaDanoRepository;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.MesaJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VisibilidadeJogada;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaJogadaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaOnlineRepository;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPresencaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaImagemService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Monta o estado da mesa como cada papel pode vê-lo. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MesaLeitura {

    /** A tela escondida fecha o canal sozinha: só conta como fora depois desta folga. */
    private static final Duration FOLGA = Duration.ofMinutes(2);

    private static final int POR_PAGINA = 30;
    private static final int MESAS_ANTERIORES = 20;
    private static final int CHAMADAS_COMPLETAS = 5;
    private static final int DANOS_SEM_JOGADA = 10;
    private static final String NAO_ENCONTRADA = "Jogada não encontrada.";

    private final MesaOnlineService mesaOnlineService;
    private final MesaOnlineRepository mesaRepository;
    private final MesaJogadaRepository jogadaRepository;
    private final MesaPedidoRepository pedidoRepository;
    private final MesaDanoRepository danoRepository;
    private final FichaAcaoSessaoRepository acaoRepository;
    private final MesaPedidoRespostaRepository respostaRepository;
    private final FichaVisibilidadeRepository visibilidadeRepository;
    private final PartesDoJogoService partes;
    private final MesaPresencaRepository presencaRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FichaRepository fichaRepository;
    private final AuthorizationService autorizacao;
    private final JogoService jogoService;
    private final CanalEventos canal;
    private final FichaImagemService fichaImagemService;

    /** Uma presença de quem continua aprovado no jogo, já com o que as duas telas mostram. */
    private record Presente(MesaPresenca presenca, Usuario usuario, String nome, boolean mestre, boolean fora) {
    }

    public EstadoDaMesaResponse estado(Long jogoId) {
        boolean mestre = autorizacao.isMestreNoJogo(jogoId);
        MesaOnline mesa = mesaOnlineService.aberta(jogoId).orElse(null);
        if (mesa == null) {
            return mestre ? MesaDoMestreResponse.FECHADA : MesaDoJogadorResponse.FECHADA;
        }
        Long eu = jogoService.getUsuarioAtualId();
        List<Presente> presentes = presentes(jogoId, mesa);
        MesaPresenca minha = presentes.stream()
                .map(Presente::presenca)
                .filter(p -> p.getUsuarioId().equals(eu))
                .findFirst()
                .orElse(null);
        boolean entrei = minha != null;
        boolean queroRolar = entrei && minha.getQuerRolarEm() != null;
        JogadasResponse pagina = pagina(mesa.getId(), mestre, null, eu);
        Map<Long, String> imagens = imagens(presentes, mestre, eu);

        if (mestre) {
            var pessoas = presentes.stream()
                    .map(p -> new MesaDoMestreResponse.Pessoa(p.nome(), imagens.get(p.presenca().getFichaId()),
                            p.usuario().urlDaFotoPequena(),
                            p.mestre(), p.usuario().getId().equals(eu), p.fora(), p.presenca().getFichaId(),
                            p.usuario().getNome(), p.presenca().getQuerRolarEm() != null))
                    .toList();
            return new MesaDoMestreResponse(true, mesa.getCodigo(), mesa.isRolagemLivre(), entrei, queroRolar,
                    pessoas, List.of(), pagina.jogadas(), pagina.temMais(),
                    pedidos(mesa.getId()), danosSemJogada(mesa.getId()));
        }
        var pessoas = presentes.stream()
                .map(p -> new MesaDoJogadorResponse.Pessoa(p.nome(), imagens.get(p.presenca().getFichaId()),
                        p.usuario().urlDaFotoPequena(),
                        p.mestre(), p.usuario().getId().equals(eu), p.fora()))
                .toList();
        return new MesaDoJogadorResponse(true, mesa.getCodigo(), mesa.isRolagemLivre(), entrei, queroRolar,
                pessoas, chamadas(mesa.getId(), eu), pagina.jogadas(), pagina.temMais());
    }

    /**
     * O endereço da miniatura do avatar, por ficha. Ao jogador não vai a imagem só do Mestre nem a de NPC
     * que ele não enxerga.
     */
    private Map<Long, String> imagens(List<Presente> presentes, boolean mestre, Long eu) {
        List<Long> ids = presentes.stream().map(p -> p.presenca().getFichaId()).filter(Objects::nonNull).distinct()
                .toList();
        Set<Long> escondidas = mestre ? Set.of() : fichaRepository.findAllById(ids).stream()
                .filter(f -> f.isNpc() && !fichaImagemService.jogadorVeNpc(f.getId(), eu))
                .map(Ficha::getId)
                .collect(Collectors.toSet());
        return fichaImagemService.avatares(ids, id -> mestre).entrySet().stream()
                .filter(avatar -> !escondidas.contains(avatar.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, avatar -> "/api/v1/fichas/" + avatar.getKey()
                        + "/imagens/" + avatar.getValue() + "/arquivo?tamanho=miniatura"));
    }

    /** As das fichas de quem lê, ainda sem jogada, da mais antiga para a mais nova. */
    private List<ChamadaResponse> chamadas(Long mesaId, Long eu) {
        List<MesaPedido> pedidos = pedidoRepository.findByMesaIdAndCanceladoEmIsNullOrderByCriadoEmDescIdDesc(mesaId)
                .reversed();
        Map<String, List<MesaPedidoResposta>> respostas = respostas(pedidos);
        Set<Long> minhas = fichaRepository.findAllById(respostas.values().stream()
                        .flatMap(List::stream).map(MesaPedidoResposta::getFichaId).distinct().toList())
                .stream()
                .filter(f -> !f.isNpc() && eu.equals(f.getJogadorId()))
                .map(Ficha::getId)
                .collect(Collectors.toSet());
        return pedidos.stream()
                .flatMap(p -> respostas.getOrDefault(p.getId(), List.of()).stream()
                        .filter(r -> r.getSituacao() != SituacaoDaChamada.ROLOU && minhas.contains(r.getFichaId()))
                        .map(r -> new ChamadaResponse(p.getId(), r.getFichaId(), p.getTitulo(), p.getTipo(),
                                p.getConfigId(), p.getAjuste(), p.getLivre(), r.getSituacao())))
                .toList();
    }

    /** As que esperam alguém e as cinco últimas completas; a cancelada sai. */
    private List<PedidoResponse> pedidos(Long mesaId) {
        List<MesaPedido> pedidos = pedidoRepository.findByMesaIdAndCanceladoEmIsNullOrderByCriadoEmDescIdDesc(mesaId);
        Map<String, List<MesaPedidoResposta>> respostas = respostas(pedidos);
        Map<Long, String> nomes = fichaRepository.findAllById(respostas.values().stream()
                        .flatMap(List::stream).map(MesaPedidoResposta::getFichaId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Ficha::getId, Ficha::getNome));
        List<PedidoResponse> lista = new ArrayList<>();
        int completas = 0;
        for (MesaPedido p : pedidos) {
            List<MesaPedidoResposta> dele = respostas.getOrDefault(p.getId(), List.of());
            boolean esperando = dele.stream().anyMatch(r -> r.getSituacao() == SituacaoDaChamada.ESPERANDO);
            if (!esperando && completas++ >= CHAMADAS_COMPLETAS) {
                continue;
            }
            lista.add(new PedidoResponse(p.getId(), p.getTitulo(), p.getTipo(), p.getConfigId(), p.getLivre(),
                    p.getAjuste(), p.getDificuldade(), p.getCriadoEm(),
                    dele.stream()
                            .map(r -> new PedidoResponse.Resposta(r.getFichaId(),
                                    nomes.getOrDefault(r.getFichaId(), "Personagem"), r.getSituacao(), r.getJogadaId()))
                            .toList()));
        }
        return lista;
    }

    private Map<String, List<MesaPedidoResposta>> respostas(List<MesaPedido> pedidos) {
        return respostaRepository.findByPedidoIdInOrderById(pedidos.stream().map(MesaPedido::getId).toList()).stream()
                .collect(Collectors.groupingBy(MesaPedidoResposta::getPedidoId));
    }

    /** A jogada como quem pede pode vê-la. */
    public JogadaResponse jogada(Long jogoId, MesaJogada jogada) {
        boolean mestre = autorizacao.isMestreNoJogo(jogoId);
        if (!mestre && jogada.getVisivelEm() == null) {
            throw new ResourceNotFoundException(NAO_ENCONTRADA);
        }
        return paraLeitor(List.of(jogada), mestre, jogoService.getUsuarioAtualId()).getFirst();
    }

    /** Sem {@code codigo}, a mesa mais recente. */
    public JogadasResponse jogadas(Long jogoId, String codigo, String antesDe) {
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        boolean mestre = autorizacao.isMestreNoJogo(jogoId);
        Long mesaId = (codigo == null
                ? mesaRepository.findFirstByJogoIdOrderByIdDesc(jogoId)
                : mesaRepository.findByJogoIdAndCodigo(jogoId, codigo))
                .map(MesaOnline::getId)
                .orElse(null);
        MesaJogada cursor = null;
        if (antesDe != null) {
            // O jogador busca só entre as visíveis: a escondida responde como a que não existe
            cursor = (mestre
                    ? jogadaRepository.findByIdAndJogoId(antesDe, jogoId)
                    : jogadaRepository.findByIdAndJogoIdAndVisivelEmIsNotNull(antesDe, jogoId))
                    .filter(j -> j.getMesaId().equals(mesaId))
                    .orElseThrow(() -> new ResourceNotFoundException(NAO_ENCONTRADA));
        }
        if (mesaId == null) {
            return new JogadasResponse(List.of(), false);
        }
        return pagina(mesaId, mestre, cursor, jogoService.getUsuarioAtualId());
    }

    /** As que já acabaram, da mais nova para a mais antiga. */
    public List<MesaAnteriorResponse> anteriores(Long jogoId) {
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        return mesaRepository.findByJogoIdOrderByIdDesc(jogoId).stream()
                .filter(mesa -> !MesaOnlineService.valendo(mesa))
                .limit(MESAS_ANTERIORES)
                .map(mesa -> new MesaAnteriorResponse(mesa.getCodigo(), mesa.getAbertaEm(),
                        mesa.getEncerradaEm() != null ? mesa.getEncerradaEm()
                                : mesa.getUltimaVisivelEm().plusHours(MesaOnlineService.HORAS_SEM_NADA)))
                .toList();
    }

    /** Pede uma a mais, que só serve para saber se há mais. */
    private JogadasResponse pagina(Long mesaId, boolean mestre, MesaJogada cursor, Long eu) {
        Limit limite = Limit.of(POR_PAGINA + 1);
        List<MesaJogada> achadas;
        if (cursor == null) {
            achadas = mestre ? jogadaRepository.todas(mesaId, limite) : jogadaRepository.visiveis(mesaId, limite);
        } else {
            achadas = mestre
                    ? jogadaRepository.todasAntesDe(mesaId, hora(cursor), cursor.getId(), limite)
                    : jogadaRepository.visiveisAntesDe(mesaId, cursor.getVisivelEm(), cursor.getId(), limite);
        }
        boolean temMais = achadas.size() > POR_PAGINA;
        return new JogadasResponse(
                paraLeitor(temMais ? achadas.subList(0, POR_PAGINA) : achadas, mestre, eu), temMais);
    }

    private List<JogadaResponse> paraLeitor(List<MesaJogada> jogadas, boolean mestre, Long eu) {
        List<Long> ids = jogadas.stream().map(MesaJogada::getFichaId).filter(Objects::nonNull).distinct().toList();
        Map<Long, Ficha> fichas = fichaRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Ficha::getId, Function.identity()));
        Set<Long> liberadas = mestre || ids.isEmpty()
                ? Set.of()
                : visibilidadeRepository.findFichaIdsLiberadas(eu, ids);
        Map<String, List<DanoResponse>> danos = mestre ? danos(jogadas) : Map.of();
        return jogadas.stream()
                .map(j -> {
                    Ficha ficha = fichas.get(j.getFichaId());
                    boolean npc = j.isNpc() || ficha != null && ficha.isNpc();
                    boolean minha = j.getAutorId().equals(eu)
                            || ficha != null && !ficha.isNpc() && eu.equals(ficha.getJogadorId());
                    // O nome do NPC é decidido a cada leitura: o Mestre pode revelá-lo ou escondê-lo depois
                    boolean comNome = j.getNomeDaFicha() != null && (mestre || !npc
                            || ficha != null && (ficha.isVisivelGlobalmente() || liberadas.contains(ficha.getId())));
                    String quem = comNome ? j.getNomeDaFicha() : "Mestre";
                    return mestre
                            ? paraMestre(j, quem, minha, danos.getOrDefault(j.getId(), List.of()))
                            : paraJogador(j, quem, minha);
                })
                .toList();
    }

    private static JogadaResponse paraJogador(MesaJogada j, String quem, boolean minha) {
        boolean anulada = j.getAnuladaEm() != null;
        if (j.getVisibilidade() == VisibilidadeJogada.SO_TOTAL) {
            return new JogadaSoTotalResponse(j.getId(), quem, j.getTotal(), hora(j), true, anulada, j.getMotivo());
        }
        return new JogadaDoJogadorResponse(j.getId(), quem, j.getTitulo(), j.getTipo(), j.getDados(), j.getBonus(),
                j.getAjuste(), j.getTotal(), hora(j), j.isFisico(), j.isSorte(), minha, anulada, j.getMotivo());
    }

    private static JogadaResponse paraMestre(MesaJogada j, String quem, boolean minha,
                                             List<DanoResponse> danos) {
        return new JogadaDoMestreResponse(j.getId(), quem, j.getTitulo(), j.getTipo(), j.getDados(), j.getBonus(),
                j.getAjuste(), j.getTotal(), hora(j), j.isFisico(), j.isSorte(), minha, j.getAnuladaEm() != null,
                j.getMotivo(), j.getVisibilidade(), j.getFichaId(), j.isNpc(), j.getPedidoId(), danos);
    }

    /** Uma busca para a página inteira. */
    private Map<String, List<DanoResponse>> danos(List<MesaJogada> jogadas) {
        List<MesaDano> achados = danoRepository.findByJogadaIdInOrderByCriadoEmAscAcaoIdAsc(
                jogadas.stream().map(MesaJogada::getId).toList());
        Map<String, FichaAcaoSessao> acoes = acoes(achados);
        return achados.stream().collect(Collectors.groupingBy(MesaDano::getJogadaId, Collectors.mapping(
                d -> resposta(d, acoes), Collectors.toList())));
    }

    /** Os que não saíram de uma jogada, para o Mestre ainda poder desfazer depois de recarregar. */
    private List<DanoResponse> danosSemJogada(Long mesaId) {
        List<MesaDano> achados = danoRepository.findByMesaIdAndJogadaIdIsNullOrderByCriadoEmDescAcaoIdDesc(
                mesaId, Limit.of(DANOS_SEM_JOGADA));
        Map<String, FichaAcaoSessao> acoes = acoes(achados);
        return achados.stream().map(d -> resposta(d, acoes)).toList();
    }

    private Map<String, FichaAcaoSessao> acoes(List<MesaDano> danos) {
        return acaoRepository.findAllById(danos.stream().map(MesaDano::getAcaoId).toList()).stream()
                .collect(Collectors.toMap(FichaAcaoSessao::getId, Function.identity()));
    }

    /** O estado do desfazer é o da ação, mesmo desfeita pela ficha. A de outra ficha não vale. */
    private static DanoResponse resposta(MesaDano dano, Map<String, FichaAcaoSessao> acoes) {
        FichaAcaoSessao acao = acoes.get(dano.getAcaoId());
        if (acao != null && !acao.getFichaId().equals(dano.getFichaId())) {
            acao = null;
        }
        return DanoResponse.de(dano, acao, acao != null ? acao.getMotivo() : null);
    }

    /** A escondida ainda não foi mostrada: o Mestre vê a hora em que rolou. */
    private static LocalDateTime hora(MesaJogada jogada) {
        return jogada.getVisivelEm() != null ? jogada.getVisivelEm() : jogada.getCriadaEm();
    }

    /** Mestre primeiro, depois a ordem de entrada. */
    private List<Presente> presentes(Long jogoId, MesaOnline mesa) {
        List<Object[]> aprovados = participanteRepository.findAprovadosParaEventos(jogoId, UsuarioStatus.BANIDO);
        Set<Long> ids = aprovados.stream().map(p -> (Long) p[0]).collect(Collectors.toSet());
        Set<Long> mestres = aprovados.stream()
                .filter(p -> p[2] == RoleJogo.MESTRE)
                .map(p -> (Long) p[0])
                .collect(Collectors.toSet());
        List<MesaPresenca> presencas = presencaRepository.findByMesaIdAndSaiuEmIsNull(mesa.getId()).stream()
                .filter(p -> ids.contains(p.getUsuarioId()))
                .sorted(Comparator.comparing((MesaPresenca p) -> !mestres.contains(p.getUsuarioId()))
                        .thenComparing(MesaPresenca::getEntrouEm)
                        .thenComparing(MesaPresenca::getId))
                .toList();
        Map<Long, Usuario> usuarios = usuarioRepository
                .findAllById(presencas.stream().map(MesaPresenca::getUsuarioId).toList()).stream()
                .collect(Collectors.toMap(Usuario::getId, Function.identity()));
        Map<Long, String> nomes = fichaRepository
                .findAllById(presencas.stream().map(MesaPresenca::getFichaId).filter(Objects::nonNull).toList())
                .stream()
                .collect(Collectors.toMap(Ficha::getId, Ficha::getNome));

        return presencas.stream()
                .map(p -> {
                    Usuario usuario = usuarios.get(p.getUsuarioId());
                    boolean mestre = mestres.contains(p.getUsuarioId());
                    // Sem o personagem, nunca o nome da conta: os jogadores leem esta lista
                    String nome = mestre ? "Mestre" : nomes.getOrDefault(p.getFichaId(), "Personagem");
                    return new Presente(p, usuario, nome, mestre, canal.foraHa(usuario.getEmail(), FOLGA));
                })
                .toList();
    }
}
