package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.filter.ChaveMcpFilter;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/** O /mcp é outra porta: entra com a chave da conexão, e nunca com a sessão do site. */
@Configuration
public class SegurancaMcp {

    private static final String METADADOS = "/.well-known/oauth-protected-resource/**";

    @Bean
    @Order(1)
    public SecurityFilterChain mcpFilterChain(HttpSecurity http, ConexaoIaService conexoes, RateLimitConfig limites,
                                              @Value("${app.frontend.url}") String site) {
        ChaveMcpFilter chave = new ChaveMcpFilter(conexoes, limites, site.replaceAll("/+$", ""));
        return http
                .securityMatcher("/mcp", METADADOS)
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(pedido -> pedido
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        // Ainda não há OAuth: 404 diz isso ao cliente; 401 o faria procurar um login
                        .requestMatchers(METADADOS).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(chave, AnonymousAuthenticationFilter.class)
                .build();
    }
}
