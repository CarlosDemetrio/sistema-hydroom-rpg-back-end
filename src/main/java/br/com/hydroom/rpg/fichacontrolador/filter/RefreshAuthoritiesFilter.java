package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutenticacaoDaConexao;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Filtro que recarrega as authorities do usuário do banco de dados a cada requisição.
 * Isso garante que mudanças na role do usuário sejam refletidas imediatamente,
 * sem necessidade de fazer logout/login. Quem foi banido recebe 401 e perde a sessão.
 * Conta pendente (ou sem registro) recebe 403 CONTA_PENDENTE em tudo que não está liberado.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshAuthoritiesFilter extends OncePerRequestFilter {

    public static final String CODIGO_CONTA_PENDENTE = "CONTA_PENDENTE";
    public static final String CODIGO_CONTA_BANIDA = "CONTA_BANIDA";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // A conexão de IA só existe dentro do /mcp. Aqui ela só chegaria por uma sessão, onde não seria
        // conferida de novo e valeria mesmo revogada
        if (authentication instanceof AutenticacaoDaConexao && !"/mcp".equals(caminho(request))) {
            encerrarSessao(request);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        // Apenas processar se for OAuth2 e estiver autenticado
        if (authentication instanceof OAuth2AuthenticationToken oauth2Token && authentication.isAuthenticated()) {
            OAuth2User oauth2User = oauth2Token.getPrincipal();
            String email = oauth2User.getAttribute("email");

            Usuario encontrado = email == null ? null : usuarioRepository.findByEmail(email).orElse(null);
            if (encontrado != null && UsuarioStatus.BANIDO.equals(encontrado.getStatus())) {
                // O canal de eventos não lê corpo: se encerrasse aqui, o código se perdia e a
                // chamada seguinte pareceria sessão vencida. Nada é entregue a ele.
                if (request.getRequestURI().substring(request.getContextPath().length()).equals("/api/v1/eventos")) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
                encerrarSessao(request);
                // Com código próprio: a tela diz que a conta foi bloqueada, e não que a sessão venceu
                recusar(request, response, HttpServletResponse.SC_UNAUTHORIZED,
                        CODIGO_CONTA_BANIDA, "Sua conta foi bloqueada pelo administrador.");
                return;
            }

            if ((encontrado == null || UsuarioStatus.PENDENTE.equals(encontrado.getStatus()))
                    && !liberadaParaPendente(request)) {
                recusar(request, response, HttpServletResponse.SC_FORBIDDEN,
                        CODIGO_CONTA_PENDENTE, "Sua conta está aguardando liberação.");
                return;
            }

            Optional.ofNullable(encontrado).ifPresent(usuario -> {
                // Verificar se as authorities precisam ser atualizadas
                String expectedAuthority = "ROLE_" + usuario.resolverRoleGlobal();
                boolean hasCorrectAuthority = authentication.getAuthorities().stream()
                        .anyMatch(auth -> auth.getAuthority().equals(expectedAuthority));

                if (!hasCorrectAuthority) {
                    // Recriar authorities com a role atualizada do banco
                    Set<GrantedAuthority> updatedAuthorities = new HashSet<>(oauth2User.getAuthorities());

                    // Remover authorities antigas de ROLE_*
                    updatedAuthorities.removeIf(auth -> auth.getAuthority().startsWith("ROLE_"));

                    // Adicionar authority correta do banco
                    updatedAuthorities.add(new SimpleGrantedAuthority(expectedAuthority));

                    // Criar novo OAuth2User com authorities atualizadas
                    OAuth2User updatedUser = new DefaultOAuth2User(
                            updatedAuthorities,
                            oauth2User.getAttributes(),
                            "email"
                    );

                    // Criar novo token com authorities atualizadas
                    OAuth2AuthenticationToken updatedToken = new OAuth2AuthenticationToken(
                            updatedUser,
                            updatedAuthorities,
                            oauth2Token.getAuthorizedClientRegistrationId()
                    );

                    // Atualizar o SecurityContext
                    SecurityContextHolder.getContext().setAuthentication(updatedToken);

                    log.debug("Authorities atualizadas para usuário ID {}: {}", usuario.getId(), expectedAuthority);
                }
            });
        }

        filterChain.doFilter(request, response);
    }

    private static String caminho(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /** Negar por padrão: só o que está aqui atende conta pendente. */
    private boolean liberadaParaPendente(HttpServletRequest request) {
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        String metodo = request.getMethod();
        return ("GET".equals(metodo) && "/api/v1/usuarios/me".equals(caminho))
                || ("POST".equals(metodo) && ("/api/v1/auth/logout".equals(caminho) || "/logout".equals(caminho)))
                || caminho.startsWith("/api/public/")
                || caminho.startsWith("/oauth2/")
                || caminho.startsWith("/login/")
                || caminho.equals("/error")
                || caminho.equals("/actuator/health")
                || caminho.startsWith("/actuator/health/");
    }

    private void recusar(HttpServletRequest request, HttpServletResponse response,
                         int status, String codigo, String mensagem) throws IOException {
        // Mapa, e não uma classe: a imagem nativa serializa sem registro de reflexão
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", LocalDateTime.now().toString());
        corpo.put("status", status);
        corpo.put("codigo", codigo);
        corpo.put("message", mensagem);
        corpo.put("path", request.getRequestURI());
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(JSON.writeValueAsString(corpo));
    }

    private void encerrarSessao(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
    }
}
