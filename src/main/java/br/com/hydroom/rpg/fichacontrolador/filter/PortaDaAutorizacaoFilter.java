package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitConfig;
import br.com.hydroom.rpg.fichacontrolador.config.ServidorDeAutorizacao;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Antes do servidor de autorização: limites, interruptor geral e conta pendente ou banida. O
 * {@link RefreshAuthoritiesFilter} e o {@link RateLimitFilter} rodam depois da segurança e nunca chegam aqui.
 * Não é um bean de propósito, como o {@link ChaveMcpFilter}.
 */
@Slf4j
@RequiredArgsConstructor
public class PortaDaAutorizacaoFilter extends OncePerRequestFilter {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** Registro de verdade tem menos de 2 KB. */
    private static final int MAXIMO_DO_REGISTRO = 64 * 1024;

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
        if (registro) {
            // Um byte além do teto basta para saber; o tamanho declarado pode faltar ou mentir
            byte[] corpo = request.getContentLengthLong() > MAXIMO_DO_REGISTRO ? null
                    : request.getInputStream().readNBytes(MAXIMO_DO_REGISTRO + 1);
            if (corpo == null || corpo.length > MAXIMO_DO_REGISTRO) {
                log.warn("Registro de IA grande demais, do IP: {}", ip);
                recusar(response, HttpStatus.CONTENT_TOO_LARGE, "invalid_client_metadata");
                return;
            }
            chain.doFilter(new CorpoLido(request, corpo), response);
            return;
        }
        if (naTela && !contaLiberada(request, response)) {
            return;
        }
        chain.doFilter(request, naTela && respostaDaTelaEmJson(request) ? new DestinoEmJson(response) : response);
    }

    /** O aceite ou a recusa, e não um pedido novo: esse traz response_type e pode levar à tela. */
    private static boolean respostaDaTelaEmJson(HttpServletRequest request) {
        return HttpMethod.POST.matches(request.getMethod())
                && request.getParameter(OAuth2ParameterNames.RESPONSE_TYPE) == null
                && String.valueOf(request.getHeader(HttpHeaders.ACCEPT)).contains(MediaType.APPLICATION_JSON_VALUE);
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

    /** O corpo já saiu da conexão para ser medido: devolve a cópia a quem vier depois. */
    private static final class CorpoLido extends HttpServletRequestWrapper {

        private final byte[] corpo;

        CorpoLido(HttpServletRequest request, byte[] corpo) {
            super(request);
            this.corpo = corpo;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream copia = new ByteArrayInputStream(corpo);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return copia.read();
                }

                @Override
                public boolean isFinished() {
                    return copia.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener ouvinte) {
                    throw new UnsupportedOperationException("O corpo já foi lido");
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }

    /**
     * A política form-action do site barra o redirecionamento para a IA depois do formulário: a tela pede o destino
     * e navega ela mesma. É o endereço que o Spring montou, e aqui ele só redireciona para retorno já conferido.
     */
    private static final class DestinoEmJson extends HttpServletResponseWrapper {

        DestinoEmJson(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void sendRedirect(String destino) throws IOException {
            setStatus(HttpStatus.OK.value());
            setContentType(MediaType.APPLICATION_JSON_VALUE);
            setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            getOutputStream().write(JSON.writeValueAsBytes(Map.of("destino", destino)));
        }
    }

    private static void recusar(HttpServletResponse response, HttpStatus status, String erro) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"" + erro + "\"}");
    }
}
