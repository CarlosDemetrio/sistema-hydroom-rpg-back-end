package br.com.hydroom.rpg.fichacontrolador.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * O mesmo open-in-view do Spring Boot, menos no canal de eventos. Lá, a gravação da sessão no
 * primeiro envio prende uma conexão ao EntityManager da requisição, que só fecha com o canal:
 * três aparelhos esgotariam o pool.
 *
 * <p>No arquivo de imagem, a conexão ficaria presa enquanto o aparelho baixa.</p>
 */
@Configuration
@ConditionalOnProperty(name = "spring.jpa.open-in-view", havingValue = "true", matchIfMissing = true)
public class OpenInViewConfig {

    /** Ter este bean desliga o registro automático do Spring Boot. */
    @Bean
    public OpenEntityManagerInViewInterceptor openEntityManagerInViewInterceptor() {
        return new OpenEntityManagerInViewInterceptor();
    }

    @Bean
    public WebMvcConfigurer openInViewForaDosEventos(OpenEntityManagerInViewInterceptor interceptor) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addWebRequestInterceptor(interceptor).excludePathPatterns("/api/v1/eventos", "/api/v1/fichas/*/imagens/*/arquivo");
            }
        };
    }
}
