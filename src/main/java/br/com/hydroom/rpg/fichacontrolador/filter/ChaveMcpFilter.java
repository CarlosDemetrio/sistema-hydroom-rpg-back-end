package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutenticacaoDaConexao;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Identifica a conexão de IA pela chave, a cada pedido. Não é um bean de propósito: como bean, o servidor
 * o poria também na frente do resto do site.
 */
@Slf4j
@RequiredArgsConstructor
public class ChaveMcpFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final ConexaoIaService conexoes;
    private final RateLimitConfig limites;
    private final String origemDoSite;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().equals(request.getContextPath() + "/mcp");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origem = request.getHeader(HttpHeaders.ORIGIN);
        if (origem != null && !origem.equalsIgnoreCase(origemDoSite)) {
            recusar(response, HttpStatus.FORBIDDEN, "Origem não permitida.");
            return;
        }
        if (!conexoes.ligada()) {
            recusar(response, HttpStatus.SERVICE_UNAVAILABLE, "As conexões de IA estão desligadas pelo administrador.");
            return;
        }
        Optional<ConexaoIa> conexao = conexoes.autenticar(chave(request));
        if (conexao.isEmpty()) {
            // Só a falha conta por IP: os usuários de uma mesma IA chegam todos pelos mesmos endereços.
            // É o da conexão, que o Spring acerta atrás do repasse; o do cabeçalho qualquer um inventa
            if (!limites.resolveFalhaMcpBucket(request.getRemoteAddr()).tryConsume(1)) {
                recusar(response, HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas sem uma chave válida. Espere um minuto.");
                return;
            }
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            recusar(response, HttpStatus.UNAUTHORIZED, "Chave ausente, vencida ou revogada.");
            return;
        }
        try {
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(new AutenticacaoDaConexao(conexao.get()));
            SecurityContextHolder.setContext(contexto);
            chain.doFilter(request, response);
            // 405 é a resposta normal ao GET que todo cliente faz para saber se há canal de eventos
            if (response.getStatus() >= HttpStatus.BAD_REQUEST.value()
                    && response.getStatus() != HttpStatus.METHOD_NOT_ALLOWED.value()) {
                log.warn("MCP: conexão {}, pedido recusado com {}", conexao.get().getId(), response.getStatus());
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** Só do cabeçalho: endereço vai para log e histórico. */
    private static String chave(HttpServletRequest request) {
        String autorizacao = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (autorizacao != null && autorizacao.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            return autorizacao.substring(BEARER.length()).trim();
        }
        return request.getHeader("x-api-key");
    }

    /** As mensagens são fixas e sem aspas: não precisam de conversor. */
    private static void recusar(HttpServletResponse response, HttpStatus status, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"status\":" + status.value() + ",\"message\":\"" + mensagem + "\"}");
    }
}
