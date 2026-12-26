package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.service.CustomOAuth2UserService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomOAuth2UserService customOAuth2UserService;
    private final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // CSRF configurado corretamente - desabilitado para APIs REST
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .ignoringRequestMatchers("/api/**", "/oauth2/**", "/login/**", "/error")
                )
                .authorizeHttpRequests(auth -> auth
                        // Fim do canal SSE: a resposta já foi autorizada e já começou
                        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                        .requestMatchers("/", "/error", "/webjars/**", "/login/**", "/oauth2/**").permitAll()
                        .requestMatchers("/api/public/**").permitAll()
                        // Swagger/OpenAPI públicos
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                        // Métricas: só pela porta interna (PortaDeMetricas); na do site, para ninguém
                        .requestMatchers(PortaDeMetricas::chegouPelaPortaInterna).permitAll()
                        .requestMatchers("/actuator/prometheus").denyAll()
                        // Actuator health público, demais endpoints requerem autenticação
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/**").authenticated()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .tokenEndpoint(token -> token
                                .accessTokenResponseClient(accessTokenResponseClient)
                        )
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService)
                        )
                        .successHandler(oauth2SuccessHandler())
                        // Só redireciona. O tratamento padrão guardaria a exceção na sessão, e ela
                        // carrega o registro do cliente Google, com o segredo, para o banco.
                        // No endereço vai só um valor fixo, nunca o texto da exceção
                        .failureHandler((request, response, exception) -> {
                            // O próximo login é outro: não pode abrir a autorização de IA que ficou para trás
                            HttpSession sessao = request.getSession(false);
                            if (sessao != null) {
                                sessao.removeAttribute("REDIRECT_URL");
                            }
                            response.sendRedirect(frontendUrl + "/login?error=" + motivoDaFalha(exception));
                        })
                )
                // Ninguém volta ao pedido recusado depois do login, e guardá-lo criava uma sessão no banco a
                // cada 401. Desligar o configurador não basta: o filtro de erros voltaria ao cache de sessão.
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                .exceptionHandling(ex -> ex
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                PathPatternRequestMatcher.pathPattern("/api/**")
                        )
                );

        return http.build();
    }

    /**
     * Define hierarquia de roles: ADMIN herda MESTRE, MESTRE herda JOGADOR.
     * Permite que usuários ADMIN acessem endpoints que exigem MESTRE ou JOGADOR,
     * e que MESTREs acessem endpoints que exigem JOGADOR.
     */
    @Bean
    public RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.fromHierarchy("""
                ROLE_ADMIN > ROLE_MESTRE
                ROLE_MESTRE > ROLE_JOGADOR
                """);
    }

    @Bean
    public AuthenticationSuccessHandler oauth2SuccessHandler() {
        return (request, response, authentication) -> {
            // Tenta obter a URL original salva antes do redirect OAuth2
            String targetUrl = request.getSession().getAttribute("REDIRECT_URL") != null
                ? (String) request.getSession().getAttribute("REDIRECT_URL")
                : frontendUrl;

            // Remove o atributo da sessão após uso
            request.getSession().removeAttribute("REDIRECT_URL");

            response.sendRedirect(targetUrl);
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Suporte a multiplas origens separadas por virgula (com ou sem espacos)
        configuration.setAllowedOrigins(
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList()
        );
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        // Headers específicos ao invés de "*" (segurança)
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "Accept",
                "X-Requested-With",
                "X-XSRF-TOKEN",
                "Cache-Control",
                "X-Cliente-Id"
        ));
        configuration.setExposedHeaders(Arrays.asList(
                "X-Total-Count",
                "X-Fichas-Recalculadas",
                "X-Selo",
                "X-Copia",
                "X-Aparelho",
                "Link"
        ));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static String motivoDaFalha(AuthenticationException falha) {
        return falha instanceof OAuth2AuthenticationException oauth
                && "user_banned".equals(oauth.getError().getErrorCode()) ? "conta_banida" : "true";
    }
}
