package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Endereço do site em produção")
class EnderecoDoSiteTest {

    private final ApplicationContextRunner servidor = new ApplicationContextRunner()
            .withUserConfiguration(EnderecoDoSite.class).withPropertyValues("spring.profiles.active=prod");

    @Test
    @DisplayName("Sem ele o servidor não parte e diz qual variável falta")
    void recusaPartir() {
        servidor.withPropertyValues("app.frontend.url=").run(c ->
                assertThat(c).getFailure().rootCause().hasMessageContaining("FRONTEND_URL"));
    }

    @Test
    @DisplayName("Com ele, parte")
    void parte() {
        servidor.withPropertyValues("app.frontend.url=https://site.test").run(c -> assertThat(c).hasNotFailed());
    }
}
