package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * O limite do login precisa vir antes da segurança, que responde sozinha ao início e à volta do Google.
 * A ordem -101 fica logo antes dela (-100) e depois dos filtros de cabeçalhos do repasse.
 * As outras rotas seguem no {@link RateLimitFilter}.
 */
@Slf4j
@Component
@Order(-101)
public class LimiteDoLoginFilter extends OncePerRequestFilter {

    // O mesmo casamento de caminho da segurança: comparar o texto cru deixaria passar "%61uthorization"
    private static final RequestMatcher ENTRADA = new OrRequestMatcher(
            PathPatternRequestMatcher.pathPattern("/oauth2/authorization/**"),
            PathPatternRequestMatcher.pathPattern("/login/oauth2/code/**"));

    private final RateLimitConfig limites;
    private final String telas;

    public LimiteDoLoginFilter(RateLimitConfig limites, @Value("${app.frontend.url}") String telas) {
        this.limites = limites;
        this.telas = telas;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return !ENTRADA.matches(request);
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String ip = RateLimitFilter.getClientIP(request);
        if (limites.resolveAuthBucket(ip).tryConsume(1)) {
            request.setAttribute(RateLimitFilter.JA_CONTADO, true);
            filterChain.doFilter(request, response);
            return;
        }
        log.warn("Rate limit excedido no login para IP: {}", ip);
        response.sendRedirect(telas + "/login?error=muitas_tentativas");
    }
}
