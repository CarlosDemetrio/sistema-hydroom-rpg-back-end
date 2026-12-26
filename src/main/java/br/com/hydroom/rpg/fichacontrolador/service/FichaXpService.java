package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CorrigirXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CorrecaoXpResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.XpHistoricoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoLancamentoXp;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.dto.response.XpLancamentoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaXpLancamento;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Consulta e correção do histórico de XP. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaXpService {

    private final FichaRepository fichaRepository;
    private final FichaXpLancamentoRepository lancamentoRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final ConfiguracaoNivelRepository nivelConfigRepository;
    private final XpDoNivel xpDoNivel;
    private final VantagemAutoConcessaoService vantagemAutoConcessaoService;
    private final HabilidadeProgressaoService habilidadeProgressaoService;
    private final FichaService fichaService;
    private final XpLancamentos xpLancamentos;
    private final RecuperacaoDoNivel recuperacaoDoNivel;
    private final CompanheirosService companheirosService;
    private final Eventos eventos;
    private final PontosFichaService pontosFichaService;
    private final FichaValidationService fichaValidationService;
    private final PartesDoJogoService partesDoJogoService;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaRenascimentoRepository renascimentoRepository;

    /** Do mais novo ao mais velho. Mestre do jogo ou dono da ficha; de NPC, só o Mestre. */
    public XpHistoricoResponse historico(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        exigirLeitura(ficha);

        List<FichaXpLancamento> lancamentos = lancamentoRepository.findByFichaIdOrderByIdDesc(fichaId);
        Set<Long> corrigidos = lancamentos.stream()
                .map(FichaXpLancamento::getCorrigeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        long xp = Objects.requireNonNullElse(ficha.getXp(), 0L);
        long registrado = lancamentos.stream().mapToLong(FichaXpLancamento::getXp).sum();

        return new XpHistoricoResponse(xp, Objects.requireNonNullElse(ficha.getNivel(), 1), xp - registrado,
                lancamentos.stream().map(l -> responder(l, corrigidos.contains(l.getId()))).toList());
    }

    /**
     * O Mestre soma ou tira XP e o nível passa a ser o do total novo, mesmo que desça. Vantagem já
     * recebida ou comprada fica. Com {@code simular}, a transação é desfeita e ninguém é avisado.
     */
    @Transactional
    public CorrecaoXpResponse corrigir(Long fichaId, CorrigirXpRequest request) {
        // Trava antes de ler o XP: duas mudanças ao mesmo tempo não se perdem
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        Long jogoId = ficha.getJogo().getId();
        if (!ehMestre(jogoId, usuarioAtual())) {
            throw new ForbiddenException("Acesso negado: somente o Mestre pode corrigir o XP.");
        }
        companheirosService.exigirXpProprio(ficha);
        long delta = request.xp();
        if (delta == 0) {
            throw new ValidationException(ValidationMessages.Ficha.XP_ZERO,
                    Map.of("xp", ValidationMessages.Ficha.XP_ZERO));
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new BusinessException(ValidationMessages.Ficha.XP_DE_FICHA_ENCERRADA);
        }
        FichaXpLancamento corrigido = request.corrigeId() == null ? null
                : exigirCorrigivel(fichaId, request.corrigeId());
        long antes = Objects.requireNonNullElse(ficha.getXp(), 0L);
        // Só quem sobe tem teto: um XP antigo acima dele ainda se corrige para baixo
        if (delta > 0) {
            LimiteDaFicha.XP.conferirSoma(antes, delta);
        }
        long total = antes + delta;
        if (total < 0) {
            throw new BusinessException(ValidationMessages.Ficha.XP_NEGATIVO);
        }

        int nivelAntes = Objects.requireNonNullElse(ficha.getNivel(), 1);
        Optional<Integer> alcancado = xpDoNivel.aoMudar(ficha, antes, total, nivelAntes);
        if (corrigido != null) {
            // Desfaz o engano: o nível de antes dele volta, mesmo que o XP a mais por renascimento peça mais
            int piso = delta < 0 ? Math.min(corrigido.getNivelAntes(), nivelAntes) : corrigido.getNivelAntes();
            Optional<Integer> comPiso = xpDoNivel.semPerder(ficha, total, piso);
            alcancado = alcancado.map(n -> Math.max(n, comPiso.orElse(n))).or(() -> comPiso);
        }
        int nivelDepois = nivelDoXp(ficha, alcancado, nivelAntes);
        ficha.setXp(total);
        ficha.setNivel(nivelDepois);
        fichaRepository.save(ficha);
        for (int n = nivelAntes + 1; n <= nivelDepois; n++) {
            vantagemAutoConcessaoService.concederVantagensParaNivel(ficha, n);
        }
        habilidadeProgressaoService.aoAlcancar(ficha, nivelAntes, nivelDepois);
        companheirosService.crescer(ficha, nivelAntes);
        fichaService.recalcularFicha(fichaId);
        boolean recuperou = recuperacaoDoNivel.aposMudarDeNivel(ficha, nivelAntes);

        List<String> avisos = nivelDepois < nivelAntes ? avisos(ficha, nivelDepois) : List.of();
        if (corrigido == null && nivelDepois < nivelAntes
                && xpDoNivel.semPerder(ficha, total, nivelAntes).orElse(nivelDepois) > nivelDepois) {
            avisos.addFirst("O nível cai de " + nivelAntes + " para " + nivelDepois
                    + ", porque cada renascimento pede mais XP.");
        }

        if (Boolean.TRUE.equals(request.simular())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return new CorrecaoXpResponse(total, nivelAntes, nivelDepois, avisos, null, recuperou);
        }
        FichaXpLancamento lancamento = xpLancamentos.registrar(ficha, TipoLancamentoXp.CORRECAO, delta,
                nivelAntes, request.motivo(), request.corrigeId());
        eventos.ficha(ficha, Parte.FICHA, "corrigiu o XP");
        companheirosService.acompanharDono(ficha);
        return new CorrecaoXpResponse(total, nivelAntes, nivelDepois, avisos, responder(lancamento, false), recuperou);
    }

    /**
     * O que passou a sobrar com o nível que desceu. Nada é retirado sozinho. NPC e companheiro não validam saldo
     * nem limite, então só ouve das vantagens.
     */
    List<String> avisos(Ficha ficha, int nivel) {
        List<String> avisos = avisosDeSaldo(ficha, nivel);
        Map<Long, Integer> perdidas = vantagemAutoConcessaoService.niveisAcimaDoAtual(ficha);
        fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                .filter(v -> v.getOrigem() == OrigemVantagem.SISTEMA
                        && perdidas.containsKey(v.getVantagemConfig().getId()))
                .map(FichaVantagem::getVantagemConfig)
                .forEach(c -> avisos.add((c.getTipoVantagem() == TipoVantagem.TITULO ? "O título " : "A vantagem ")
                        + c.getNome() + " veio com o nível " + perdidas.get(c.getId()) + " e continua na ficha."));
        return avisos;
    }

    /** Ponto gasto a mais e atributo acima do teto. */
    List<String> avisosDeSaldo(Ficha ficha, int nivel) {
        List<String> avisos = new ArrayList<>();
        Long fichaId = ficha.getId();
        Long jogoId = ficha.getJogo().getId();

        if (!ficha.semSaldoDePontos()) {
            PontosFichaService.PontosFicha totais = pontosFichaService.calcularTotais(ficha);
            List<FichaAtributo> atributos = fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
            if (totais.temNivelConfigurado()) {
                avisarSobra(avisos, PontosFichaService.atributosGastos(atributos) - totais.atributo(), "atributo");
                if (partesDoJogoService.ligada(jogoId, ParteDoJogo.APTIDOES)) {
                    avisarSobra(avisos, PontosFichaService.aptidoesGastas(
                            fichaAptidaoRepository.findByFichaIdWithConfig(fichaId)) - totais.aptidao(), "aptidão");
                }
            }
            avisarSobra(avisos, PontosFichaService.vantagensGastas(
                    fichaVantagemRepository.findByFichaIdWithConfig(fichaId)) - totais.vantagem(), "vantagem");
            fichaValidationService.atributosAcimaDoTeto(atributos, fichaValidationService.tetoDeAtributo(ficha))
                    .forEach(nome -> avisos.add(nome + " passa do limite do nível " + nivel + "."));
        }
        return avisos;
    }

    private static void avisarSobra(List<String> avisos, int sobra, String tipo) {
        if (sobra > 0) {
            avisos.add((sobra == 1 ? "Sobra 1 ponto de " + tipo + " gasto" : "Sobram " + sobra + " pontos de " + tipo
                    + " gastos") + " a mais.");
        }
    }

    private FichaXpLancamento exigirCorrigivel(Long fichaId, Long lancamentoId) {
        FichaXpLancamento original = lancamentoRepository.findByIdAndFichaId(lancamentoId, fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Lançamento de XP não encontrado: " + lancamentoId));
        if (original.getTipo() == TipoLancamentoXp.CORRECAO) {
            throw new BusinessException(ValidationMessages.Ficha.XP_CORRECAO_DE_CORRECAO);
        }
        if (original.getTipo() == TipoLancamentoXp.RENASCIMENTO
                || renascimentoRepository.findFirstByFichaIdAndInformadoIsNullAndDesfeitoEmIsNullOrderByIdDesc(fichaId)
                .filter(ato -> ato.getLancamentoXpId() != null && lancamentoId <= ato.getLancamentoXpId()).isPresent()) {
            throw new BusinessException("Este XP é de antes do renascimento.");
        }
        if (lancamentoRepository.existsByCorrigeId(lancamentoId)) {
            throw new BusinessException(ValidationMessages.Ficha.XP_JA_CORRIGIDO);
        }
        return original;
    }

    /** Mínimo 1; num jogo sem tabela de níveis, o nível fica como está. */
    int nivelDoXp(Ficha ficha, Optional<Integer> alcancado, int atual) {
        return alcancado.map(n -> Math.max(1, n)).orElseGet(() -> nivelConfigRepository
                .findByJogoIdOrderByNivel(ficha.getJogo().getId()).isEmpty() ? atual : 1);
    }

    private static XpLancamentoResponse responder(FichaXpLancamento l, boolean corrigido) {
        return new XpLancamentoResponse(l.getId(), l.getTipo(), l.getXp(), l.getTotalDepois(), l.getNivelAntes(),
                l.getNivelDepois(), l.getMotivo(), l.getAutorNome(), l.getCreatedAt(), l.getCorrigeId(), corrigido);
    }

    void exigirLeitura(Ficha ficha) {
        Usuario usuario = usuarioAtual();
        Long jogoId = ficha.getJogo().getId();
        if (ehMestre(jogoId, usuario)) {
            return;
        }
        if (ficha.isNpc() || !usuario.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para ver o histórico de XP desta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuario.getId());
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
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
