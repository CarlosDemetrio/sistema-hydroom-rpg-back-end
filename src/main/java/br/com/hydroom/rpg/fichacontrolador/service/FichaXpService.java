package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.XpHistoricoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.XpLancamentoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaXpLancamento;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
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

    private static XpLancamentoResponse responder(FichaXpLancamento l, boolean corrigido) {
        return new XpLancamentoResponse(l.getId(), l.getTipo(), l.getXp(), l.getTotalDepois(), l.getNivelAntes(),
                l.getNivelDepois(), l.getMotivo(), l.getAutorNome(), l.getCreatedAt(), l.getCorrigeId(), corrigido);
    }

    private void exigirLeitura(Ficha ficha) {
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
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.MESTRE);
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
