package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NPC escondido, para quem não é Mestre do jogo, é uma ficha que não existe: a recusa não pode
 * confirmar que ele está lá. Mestre e administrador seguem para as regras de cada service.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NpcEscondido {

    private final FichaRepository fichaRepository;
    private final FichaVisibilidadeRepository visibilidadeRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;

    public void recusar(Long fichaId) {
        if (authorizationService.isAdmin()) {
            return;
        }
        // Ficha que não existe sai por aqui também, para a mensagem ser a mesma em todas as rotas
        Object[] ficha = fichaRepository.findExposicao(fichaId).stream().findFirst()
                .orElseThrow(() -> naoEncontrada(fichaId));
        boolean npc = (Boolean) ficha[0];
        boolean visivelATodos = (Boolean) ficha[1];
        if (!npc || visivelATodos) {
            return;
        }
        Long jogoId = (Long) ficha[2];
        Long usuarioId = usuarioRepository
                .findByEmail(SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> naoEncontrada(fichaId))
                .getId();
        if (participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            return;
        }
        boolean liberado = visibilidadeRepository.existsByFichaIdAndJogadorId(fichaId, usuarioId)
                && authorizationService.participaDoJogo(jogoId, usuarioId);
        if (!liberado) {
            throw naoEncontrada(fichaId);
        }
    }

    private static ResourceNotFoundException naoEncontrada(Long fichaId) {
        return new ResourceNotFoundException("Ficha não encontrada: " + fichaId);
    }
}
