package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.config.ServidorDeAutorizacao;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Antes do servidor de autorização: limites, interruptor geral e conta pendente ou banida. O
 * {@link RefreshAuthoritiesFilter} e o {@link RateLimitFilter} rodam depois da segurança e nunca chegam aqui.
 * Não é um bean de propósito, como o {@link ChaveMcpFilter}.
 */
@Slf4j
@RequiredArgsConstructor
public class PortaDaAutorizacaoFilter extends OncePerRequestFilter {

    private final String site;
    private final ConexaoIaService conexoes;
    private final UsuarioRepository usuarios;
    private final RateLimitConfig limites;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String caminho = request.getServletPath();
        String ip = RateLimitFilter.getClientIP(request);
        boolean naTela = caminho.equals(ServidorDeAutorizacao.AUTORIZAR);
        boolean registro = caminho.equals(ServidorDeAutorizacao.REGISTRAR);
        // A tela é aberta pela pessoa, no endereço dela; o resto, pela IA, que divide o endereço com muita gente
        var balde = naTela ? limites.resolveAuthBucket(ip)
                : registro ? limites.resolveRegistroIaBucket(ip) : limites.resolveTokenIaBucket(ip);
        if (!balde.tryConsume(1)) {
            log.warn("Limite de pedidos das IAs excedido em {} para IP: {}", caminho, ip);
            if (naTela) {
                response.sendRedirect(site + "/login?error=muitas_tentativas");
            } else {
                recusar(response, HttpStatus.TOO_MANY_REQUESTS, "too_many_requests");
            }
            return;
        }
        boolean metadados = caminho.startsWith("/.well-known/");
        // 503, e não um erro do OAuth: a IA guarda os tokens e volta a funcionar quando o recurso for religado
        if (!metadados && !caminho.equals(ServidorDeAutorizacao.REVOGAR) && !conexoes.ligada()) {
            recusar(response, HttpStatus.SERVICE_UNAVAILABLE, "temporarily_unavailable");
            return;
        }
        if (naTela && !contaLiberada(request, response)) {
            return;
        }
        chain.doFilter(request, response);
    }

    /** Sem sessão passa: quem manda entrar é a própria cadeia. */
    private boolean contaLiberada(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Authentication pessoa = SecurityContextHolder.getContext().getAuthentication();
        if (pessoa == null) {
            return true;
        }
        UsuarioStatus situacao = usuarios.findByEmail(pessoa.getName()).map(Usuario::getStatus).orElse(null);
        if (situacao == UsuarioStatus.ATIVO) {
            return true;
        }
        if (situacao == UsuarioStatus.BANIDO) {
            SecurityContextHolder.clearContext();
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
            response.sendRedirect(site + "/login?error=conta_banida");
        } else {
            // A tela do site já explica que a conta espera liberação
            response.sendRedirect(site);
        }
        return false;
    }

    private static void recusar(HttpServletResponse response, HttpStatus status, String erro) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"" + erro + "\"}");
    }
}
