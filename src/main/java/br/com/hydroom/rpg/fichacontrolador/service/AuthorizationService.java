package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bean de autorização contextual. Uso via SpEL em @PreAuthorize.
 * ADMIN tem bypass total em todos os métodos de jogo/ficha.
 */
@Component("authz")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthorizationService {

    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FichaRepository fichaRepository;
    private final VantagemConfigRepository vantagemConfigRepository;

    public boolean isAdmin() {
        return hasAuthority("ROLE_ADMIN");
    }

    public boolean isMestreNoJogo(Long jogoId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            jogoId, userId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    public boolean isParticipanteNoJogo(Long jogoId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
            jogoId, userId, StatusParticipante.APROVADO);
    }

    /** Vale o jogo da própria vantagem, não o que veio no endereço. Se ela não existe, segue para o 404. */
    public boolean podeLerVantagem(Long vantagemId) {
        Long userId = currentUserId();
        if (userId == null) return false;
        return vantagemConfigRepository.findJogoIdById(vantagemId)
            .map(jogoId -> participaDoJogo(jogoId, userId))
            .orElse(true);
    }

    public boolean isAutenticado() {
        return currentUserId() != null;
    }

    public boolean isMestreDaFicha(Long fichaId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || fichaId == null) return false;
        return fichaRepository.findJogoIdById(fichaId)
            .map(jogoId -> participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, userId, RoleJogo.MESTRE, StatusParticipante.APROVADO))
            .orElse(false);
    }

    public boolean isDonoDaFicha(Long fichaId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || fichaId == null) return false;
        return fichaRepository.existsByIdAndJogadorId(fichaId, userId)
            && fichaRepository.findJogoIdById(fichaId)
                .map(jogoId -> participaDoJogo(jogoId, userId))
                .orElse(false);
    }

    /**
     * Ter o {@code jogadorId} da ficha só vale enquanto se participa do jogo dela: banido, removido,
     * rejeitado ou pendente fica de fora. Mestre e administrador não dependem disso.
     */
    public boolean participaDoJogo(Long jogoId, Long usuarioId) {
        return isAdmin()
            || participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
                jogoId, usuarioId, StatusParticipante.APROVADO)
            || participanteRepository.existsByJogoIdAndUsuarioIdAndRole(jogoId, usuarioId, RoleJogo.MESTRE);
    }

    /** Recusa quem não participa do jogo. Chamar depois das outras recusas, que têm mensagem própria. */
    public void exigirParticipacao(Long jogoId, Long usuarioId) {
        if (!participaDoJogo(jogoId, usuarioId)) {
            throw new ForbiddenException("Você não participa mais deste jogo.");
        }
    }

    private boolean hasAuthority(String authority) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals(authority));
    }

    private Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        Object principal = auth.getPrincipal();
        String email = null;
        if (principal instanceof org.springframework.security.oauth2.core.user.OAuth2User oAuth2User) {
            email = oAuth2User.getAttribute("email");
        } else if (principal instanceof String s) {
            email = s; // @WithMockUser usa username como string
        }
        if (email == null) return null;
        return usuarioRepository.findByEmail(email)
            .map(u -> u.getId())
            .orElse(null);
    }
}
