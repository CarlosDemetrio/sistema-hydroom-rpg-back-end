package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutenticacaoDaConexao;
import jakarta.persistence.EntityManager;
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
    private final EntityManager entityManager;

    public boolean isAdmin() {
        return hasAuthority("ROLE_ADMIN");
    }

    // ===== CONEXÃO DE IA =====

    /** Para o que só a própria pessoa faz, pelo site: decidir proposta, importar, mexer em conexões. */
    public void exigirPessoa() {
        if (conexao() != null) {
            throw new ForbiddenException("Uma conexão de IA não pode fazer isso. Só a própria pessoa, pelo site.");
        }
    }

    public void exigirQuePropoe() {
        AutenticacaoDaConexao conexao = conexao();
        if (conexao != null && conexao.getNivel() != NivelConexaoIa.PROPOR) {
            throw new ForbiddenException("Esta conexão só lê. Para propor mudanças, crie uma chave com essa permissão.");
        }
    }

    /** Uma conexão só alcança o jogo para que foi criada, mesmo que a pessoa participe de outros. */
    public boolean alcanca(Long jogoId) {
        AutenticacaoDaConexao conexao = conexao();
        return conexao == null || conexao.getJogoId().equals(jogoId);
    }

    private static AutenticacaoDaConexao conexao() {
        return SecurityContextHolder.getContext().getAuthentication() instanceof AutenticacaoDaConexao c ? c : null;
    }

    // ===== JOGO E FICHA =====

    public boolean isMestreNoJogo(Long jogoId) {
        if (isAdmin()) return true;
        if (!alcanca(jogoId)) return false;
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            jogoId, userId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    public boolean isParticipanteNoJogo(Long jogoId) {
        if (isAdmin()) return true;
        if (!alcanca(jogoId)) return false;
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
            jogoId, userId, StatusParticipante.APROVADO);
    }

    /**
     * Participa do jogo a que o registro pertence. Vale o jogo do próprio registro, não o que veio no
     * endereço; em sub-listas, o do registro dono. Registro inexistente dá 404.
     */
    public boolean participaDe(TipoConfiguracao tipo, Long id) {
        return conferir(tipo, id, null, false);
    }

    /** Como {@link #participaDe(TipoConfiguracao, Long)}, e o jogo do endereço tem de ser o do registro. */
    public boolean participaDe(TipoConfiguracao tipo, Long id, Long jogoDoEndereco) {
        return conferir(tipo, id, jogoDoEndereco, false);
    }

    /** É o Mestre do jogo a que o registro pertence. */
    public boolean mestreDe(TipoConfiguracao tipo, Long id) {
        return conferir(tipo, id, null, true);
    }

    /** Como {@link #mestreDe(TipoConfiguracao, Long)}, e o jogo do endereço tem de ser o do registro. */
    public boolean mestreDe(TipoConfiguracao tipo, Long id, Long jogoDoEndereco) {
        return conferir(tipo, id, jogoDoEndereco, true);
    }

    private boolean conferir(TipoConfiguracao tipo, Long id, Long jogoDoEndereco, boolean soMestre) {
        if (isAdmin()) return true;
        String email = currentEmail();
        if (email == null) return false;
        Object[] achado = entityManager.createQuery(tipo.consulta(soMestre), Object[].class)
            .setParameter("id", id)
            .setParameter("email", email)
            .getResultStream().findFirst()
            .orElseThrow(() -> new ResourceNotFoundException(tipo.nome, id));
        if ((Long) achado[1] == 0 || !alcanca((Long) achado[0])) return false;
        // Só depois da recusa: quem está fora não descobre de que jogo é o registro
        if (jogoDoEndereco != null && !jogoDoEndereco.equals(achado[0])) {
            throw new ResourceNotFoundException(tipo.nome, id);
        }
        return true;
    }

    public boolean isAutenticado() {
        return currentUserId() != null;
    }

    public boolean isMestreDaFicha(Long fichaId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || fichaId == null) return false;
        return fichaRepository.findJogoIdById(fichaId)
            .filter(this::alcanca)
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
            || alcanca(jogoId)
            && (participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
                    jogoId, usuarioId, StatusParticipante.APROVADO)
                || participanteRepository.existsByJogoIdAndUsuarioIdAndRole(jogoId, usuarioId, RoleJogo.MESTRE));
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
        String email = currentEmail();
        if (email == null) return null;
        return usuarioRepository.findByEmail(email)
            .map(u -> u.getId())
            .orElse(null);
    }

    private String currentEmail() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        Object principal = auth.getPrincipal();
        if (principal instanceof org.springframework.security.oauth2.core.user.OAuth2User oAuth2User) {
            return oAuth2User.getAttribute("email");
        }
        // @WithMockUser usa username como string
        return principal instanceof String s ? s : null;
    }
}
