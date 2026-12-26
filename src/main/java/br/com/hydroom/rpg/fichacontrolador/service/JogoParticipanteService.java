package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service para gerenciamento do fluxo de participação em jogos.
 * Cobre: solicitação de entrada, aprovação, rejeição e banimento.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class JogoParticipanteService {

    private static final String BANIDO_DO_JOGO = "Você foi banido deste jogo pelo Mestre.";

    private final JogoParticipanteRepository participanteRepository;
    private final JogoRepository jogoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Eventos eventos;
    private final PartesDoJogoService partesDoJogoService;
    private final ConexaoIaService conexoesIa;

    /**
     * Jogador entra em um jogo. Nasce APROVADO, ou PENDENTE se o jogo pede a aprovação do Mestre.
     *
     * <p>Implementa a strategy "Reactivate": reutiliza o registro existente (incluindo soft-deleted)
     * em vez de criar um novo, preservando a unique constraint (jogo_id, usuario_id).</p>
     */
    @Transactional
    public JogoParticipante solicitar(Long jogoId) {
        Usuario usuario = getUsuarioAtual();
        // Trava o jogo: dois toques juntos não criam duas linhas
        Jogo jogo = jogoRepository.findByIdParaAlterar(jogoId)
            .orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));

        // Vale em qualquer situação: a linha de Mestre não pode virar pedido de entrada
        if (participanteRepository.findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.MESTRE).isPresent()) {
            throw new BusinessException("O Mestre não pode solicitar entrada no seu próprio jogo.");
        }

        var existente = participanteRepository
            .findByJogoIdAndUsuarioIdIncluindoRemovidos(jogoId, usuario.getId());

        if (existente.filter(p -> StatusParticipante.BANIDO.equals(p.getStatus())).isPresent()) {
            throw new ConflictException(BANIDO_DO_JOGO);
        }
        // Mestre removido volta como Jogador: só a linha de JOGADOR é reativada
        existente = participanteRepository.findJogadorIncluindoRemovidos(jogoId, usuario.getId());

        boolean comAprovacao = partesDoJogoService.doJogo(jogoId).entradaComAprovacao();
        StatusParticipante novo = comAprovacao ? StatusParticipante.PENDENTE : StatusParticipante.APROVADO;
        String aviso = comAprovacao ? "pediu para entrar no jogo" : "entrou no jogo";

        if (existente.isPresent()) {
            JogoParticipante p = existente.get();

            if (StatusParticipante.BANIDO.equals(p.getStatus())) {
                throw new ConflictException(BANIDO_DO_JOGO);
            }
            if (StatusParticipante.APROVADO.equals(p.getStatus()) && p.isActive()) {
                throw new ConflictException("Você já é participante aprovado deste jogo.");
            }
            if (comAprovacao && StatusParticipante.PENDENTE.equals(p.getStatus()) && p.isActive()) {
                throw new ConflictException("Você já possui uma solicitação pendente neste jogo.");
            }

            // Pendente sem a chave, REJEITADO ou REMOVIDO (soft-deleted, não-BANIDO): reativar registro
            p.setStatus(novo);
            p.restore();
            log.info("Reativando participação {} para usuário {} no jogo {}", p.getId(), usuario.getId(), jogoId);
            eventos.participantes(jogoId, usuario.getId(), aviso);
            return participanteRepository.save(p);
        }

        JogoParticipante participante = JogoParticipante.builder()
            .jogo(jogo)
            .usuario(usuario)
            .role(RoleJogo.JOGADOR)
            .status(novo)
            .build();

        log.info("Usuário {} entrou no jogo {} como {}", usuario.getId(), jogoId, novo);
        participante = participanteRepository.save(participante);
        eventos.participantes(jogoId, usuario.getId(), aviso);
        return participante;
    }

    /**
     * Mestre aprova uma solicitação pendente.
     */
    @Transactional
    public JogoParticipante aprovar(Long jogoId, Long participanteId) {
        travarJogo(jogoId);
        Usuario mestre = getUsuarioAtual();
        assertMestre(jogoId, mestre.getId());

        JogoParticipante participante = buscarParticipante(jogoId, participanteId);
        assertStatus(participante, StatusParticipante.PENDENTE, "aprovar");

        participante.setStatus(StatusParticipante.APROVADO);
        log.info("Mestre {} aprovou participante {} no jogo {}", mestre.getId(), participanteId, jogoId);
        eventos.participantes(jogoId, participante.getUsuario().getId(), "aprovou um jogador");
        return participanteRepository.save(participante);
    }

    /**
     * Mestre rejeita uma solicitação pendente.
     */
    @Transactional
    public JogoParticipante rejeitar(Long jogoId, Long participanteId) {
        travarJogo(jogoId);
        Usuario mestre = getUsuarioAtual();
        assertMestre(jogoId, mestre.getId());

        JogoParticipante participante = buscarParticipante(jogoId, participanteId);
        assertStatus(participante, StatusParticipante.PENDENTE, "rejeitar");

        participante.setStatus(StatusParticipante.REJEITADO);
        log.info("Mestre {} rejeitou participante {} no jogo {}", mestre.getId(), participanteId, jogoId);
        eventos.participantes(jogoId, participante.getUsuario().getId(), "recusou um pedido de entrada");
        return participanteRepository.save(participante);
    }

    /**
     * Mestre bane um participante APROVADO.
     */
    @Transactional
    public JogoParticipante banir(Long jogoId, Long participanteId) {
        travarJogo(jogoId);
        Usuario mestre = getUsuarioAtual();
        assertMestre(jogoId, mestre.getId());

        JogoParticipante participante = buscarParticipante(jogoId, participanteId);
        exigirOutroMestre(jogoId, participante);
        if (participante.isMestre()) {
            throw new BusinessException("O Mestre não pode se banir do próprio jogo.");
        }
        assertStatus(participante, StatusParticipante.APROVADO, "banir");

        participante.setStatus(StatusParticipante.BANIDO);
        conexoesIa.revogarDoJogo(jogoId, participante.getUsuario().getId());
        log.info("Mestre {} baniu participante {} no jogo {}", mestre.getId(), participanteId, jogoId);
        eventos.participantes(jogoId, participante.getUsuario().getId(), "baniu um jogador");
        return participanteRepository.save(participante);
    }

    /**
     * Mestre desbane participante BANIDO, retornando-o ao status APROVADO.
     */
    @Transactional
    public JogoParticipante desbanir(Long jogoId, Long participanteId) {
        Usuario mestre = getUsuarioAtual();
        assertMestre(jogoId, mestre.getId());

        JogoParticipante participante = buscarParticipante(jogoId, participanteId);
        assertStatus(participante, StatusParticipante.BANIDO, "desbanir");

        participante.setStatus(StatusParticipante.APROVADO);
        log.info("Mestre {} desbaniu participante {} no jogo {}", mestre.getId(), participanteId, jogoId);
        eventos.participantes(jogoId, participante.getUsuario().getId(), "desbaniu um jogador");
        return participanteRepository.save(participante);
    }

    /**
     * Mestre remove provisoriamente um participante APROVADO (soft delete).
     * O jogador pode re-solicitar via strategy Reactivate.
     */
    @Transactional
    public void remover(Long jogoId, Long participanteId) {
        travarJogo(jogoId);
        Usuario mestre = getUsuarioAtual();
        assertMestre(jogoId, mestre.getId());

        JogoParticipante participante = buscarParticipante(jogoId, participanteId);
        exigirOutroMestre(jogoId, participante);
        assertStatus(participante, StatusParticipante.APROVADO, "remover");

        participante.delete();
        log.info("Mestre {} removeu participante {} do jogo {}", mestre.getId(), participanteId, jogoId);
        participanteRepository.save(participante);
        conexoesIa.revogarDoJogo(jogoId, participante.getUsuario().getId());
        eventos.participantes(jogoId, participante.getUsuario().getId(), "removeu um jogador");
    }

    /**
     * Retorna o status de participação do usuário autenticado no jogo.
     * Retorna Optional.empty() se nunca solicitou ou se o registro foi removido.
     */
    public Optional<JogoParticipante> meuStatus(Long jogoId) {
        Usuario usuario = getUsuarioAtual();
        // Com dois papéis no jogo vale o de JOGADOR; o Mestre sem esse papel continua vendo o seu.
        return participanteRepository.findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.JOGADOR)
            .or(() -> participanteRepository.findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.MESTRE));
    }

    /**
     * Usuário cancela a própria solicitação PENDENTE (soft delete do registro).
     */
    @Transactional
    public void cancelarSolicitacao(Long jogoId) {
        travarJogo(jogoId);
        Usuario usuario = getUsuarioAtual();

        JogoParticipante participante = participanteRepository
            .findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.JOGADOR)
            .orElseThrow(() -> new ResourceNotFoundException("Participacao", jogoId));

        assertStatus(participante, StatusParticipante.PENDENTE, "cancelar solicitacao");

        participante.delete();
        log.info("Usuário {} cancelou solicitação no jogo {}", usuario.getId(), jogoId);
        participanteRepository.save(participante);
        eventos.participantes(jogoId, usuario.getId(), "cancelou o pedido de entrada");
    }

    /**
     * Mestre entra no seu próprio jogo como Jogador (dual-role — S027-T8).
     * Idempotente: se JP(JOGADOR) já existe e está ativo, retorna o existente sem criar duplicata.
     */
    @Transactional
    public JogoParticipante entrarComoJogador(Long jogoId) {
        travarJogo(jogoId);
        Usuario usuario = getUsuarioAtual();
        recusarBanido(jogoId, usuario.getId());

        participanteRepository.findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.JOGADOR)
            .ifPresent(jp -> { throw new ConflictException("Você já está inscrito como Jogador neste jogo."); });

        Jogo jogo = jogoRepository.findById(jogoId)
            .orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));

        // Quem saiu e volta reaproveita a linha excluída
        JogoParticipante jp = participanteRepository.findJogadorIncluindoRemovidos(jogoId, usuario.getId())
            .orElseGet(() -> JogoParticipante.builder()
                .jogo(jogo)
                .usuario(usuario)
                .role(RoleJogo.JOGADOR)
                .build());
        jp.restore();
        jp.setStatus(StatusParticipante.APROVADO);

        log.info("Mestre {} entrou como Jogador no jogo {}", usuario.getId(), jogoId);
        eventos.participantes(jogoId, usuario.getId(), "entrou também como jogador");
        return participanteRepository.save(jp);
    }

    /**
     * Mestre sai do seu próprio jogo como Jogador (soft delete do JP(JOGADOR) — S027-T8).
     * Idempotente: se JP(JOGADOR) não existe, não lança erro.
     * O JP(MESTRE) nunca é afetado.
     */
    @Transactional
    public void sairComoJogador(Long jogoId) {
        travarJogo(jogoId);
        Usuario usuario = getUsuarioAtual();
        recusarBanido(jogoId, usuario.getId());

        participanteRepository
            .findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.JOGADOR)
            .ifPresent(jp -> {
                jp.delete();
                participanteRepository.save(jp);
                eventos.participantes(jogoId, usuario.getId(), "saiu do papel de jogador");
                log.info("Mestre {} saiu como Jogador do jogo {}", usuario.getId(), jogoId);
            });
    }

    private void recusarBanido(Long jogoId, Long usuarioId) {
        if (participanteRepository.findJogadorIncluindoRemovidos(jogoId, usuarioId)
                .filter(p -> StatusParticipante.BANIDO.equals(p.getStatus())).isPresent()) {
            throw new ForbiddenException(BANIDO_DO_JOGO);
        }
    }

    /**
     * Lista participantes: Mestre vê todos (com filtro opcional); Jogador vê apenas APROVADOS.
     */
    public List<JogoParticipante> listar(Long jogoId, StatusParticipante filtroStatus) {
        Usuario usuario = getUsuarioAtual();
        boolean ehMestre = participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            jogoId, usuario.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (ehMestre) {
            return participanteRepository.findByJogoIdAndStatusOpcional(jogoId, filtroStatus);
        }
        return participanteRepository.findByJogoIdAndStatus(jogoId, StatusParticipante.APROVADO);
    }

    /**
     * Um pedido por vez mexe nas participações do jogo: cada um lê o que o anterior gravou. Chamar antes de ler qualquer participação.
     */
    private void travarJogo(Long jogoId) {
        jogoRepository.findByIdParaAlterar(jogoId);
    }

    private void exigirOutroMestre(Long jogoId, JogoParticipante alvo) {
        if (alvo.isMestre() && alvo.isAprovado() && participanteRepository
                .findByJogoIdAndRole(jogoId, RoleJogo.MESTRE).stream()
                .filter(JogoParticipante::isAprovado)
                .count() <= 1) {
            throw new ConflictException(
                    "Este é o único Mestre do jogo e não pode sair dele.");
        }
    }

    private JogoParticipante buscarParticipante(Long jogoId, Long participanteId) {
        JogoParticipante participante = participanteRepository.findById(participanteId)
            .orElseThrow(() -> new ResourceNotFoundException("JogoParticipante", participanteId));
        if (!participante.getJogo().getId().equals(jogoId)) {
            throw new ResourceNotFoundException("JogoParticipante", participanteId);
        }
        return participante;
    }

    private void assertMestre(Long jogoId, Long usuarioId) {
        if (!participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException("Apenas o Mestre do jogo pode realizar esta ação.");
        }
    }

    private void assertStatus(JogoParticipante participante, StatusParticipante esperado, String acao) {
        if (!esperado.equals(participante.getStatus())) {
            throw new BusinessException(
                "Não é possível " + acao + " participante com situação " + participante.getStatus().name().toLowerCase(java.util.Locale.ROOT) + ".");
        }
    }

    private Usuario getUsuarioAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        return usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
