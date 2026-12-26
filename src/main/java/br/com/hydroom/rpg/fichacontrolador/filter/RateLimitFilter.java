package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutenticacaoDaConexao;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.nio.ByteBuffer;

/**
 * Filtro de Rate Limiting aplicado a todas as requisições.
 * Protege contra ataques de força bruta e DoS/DDoS.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    /** Marca o pedido que o {@link LimiteDoLoginFilter} já contou. */
    static final String JA_CONTADO = RateLimitFilter.class.getName() + ".contado";

    private final RateLimitConfig rateLimitConfig;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return request.getAttribute(JA_CONTADO) != null;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String clientIP = getClientIP(request);
        String requestURI = request.getRequestURI();

        // Seleciona bucket apropriado baseado no endpoint
        Bucket bucket = selectBucket(clientIP, requestURI);

        // Tenta consumir 1 token
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            // Token consumido com sucesso - requisição permitida

            // Adiciona headers informativos (opcional)
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));

            filterChain.doFilter(request, response);
        } else {
            // Rate limit excedido - bloqueia requisição

            long waitForRefill = probe.getNanosToWaitForRefill() / 1_000_000_000; // converter para segundos

            log.warn("Rate limit excedido para IP: {} no endpoint: {} - Aguardar {} segundos",
                    clientIP, requestURI, waitForRefill);

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.addHeader("X-Rate-Limit-Retry-After-Seconds", String.valueOf(waitForRefill));
            response.setContentType("application/json");
            response.getWriter().write(String.format(
                    "{\"error\":\"Too Many Requests\",\"message\":\"Rate limit excedido. Tente novamente em %d segundos.\",\"retryAfter\":%d}",
                    waitForRefill, waitForRefill
            ));
        }
    }

    /**
     * Seleciona o bucket apropriado baseado no endpoint.
     */
    private Bucket selectBucket(String clientIP, String requestURI) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof AutenticacaoDaConexao conexao) {
            return rateLimitConfig.resolveMcpBucket(conexao.getConexaoId());
        }
        if (requestURI.startsWith("/api/public")) {
            return rateLimitConfig.resolvePublicBucket(clientIP);
        } else if (requestURI.contains("/login") || requestURI.contains("/oauth2")) {
            return rateLimitConfig.resolveAuthBucket(clientIP);
        } else {
            return rateLimitConfig.resolveBucket(clientIP);
        }
    }

    /**
     * Só o endereço da conexão. Atrás do repasse o Spring já o acerta; ler X-Forwarded-For ou
     * X-Real-IP à mão deixaria qualquer um inventar um endereço e recomeçar o limite.
     * Em IPv6 vale a faixa /64, que costuma ser a casa inteira: trocar de endereço dentro dela
     * também recomeçaria o limite.
     */
    static String getClientIP(HttpServletRequest request) {
        String endereco = request.getRemoteAddr();
        try {
            // ofLiteral só interpreta o texto, sem consultar nome; o IPv4 escrito como IPv6 volta IPv4.
            InetAddress ip = InetAddress.ofLiteral(endereco.split("%", 2)[0]);
            if (ip instanceof Inet4Address) {
                return ip.getHostAddress();
            }
            ByteBuffer faixa = ByteBuffer.wrap(ip.getAddress());
            return String.format("%x:%x:%x:%x::/64",
                    faixa.getShort() & 0xffff, faixa.getShort() & 0xffff,
                    faixa.getShort() & 0xffff, faixa.getShort() & 0xffff);
        } catch (IllegalArgumentException naoEEndereco) {
            return endereco;
        }
    }
}
