package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Login de teste fora da produção")
class LoginSoPeloGoogleTest {

    private static final String FALSO = "http://google-falso:8399";

    private static ClientRegistration.Builder google() {
        return CommonOAuth2Provider.GOOGLE.getBuilder("google").clientId("qa").clientSecret("qa");
    }

    private static ApplicationContextRunner servidor(String perfil, ClientRegistration registro) {
        return new ApplicationContextRunner()
                .withBean(ClientRegistrationRepository.class, () -> new InMemoryClientRegistrationRepository(registro))
                .withUserConfiguration(LoginSoPeloGoogle.class)
                .withPropertyValues("spring.profiles.active=" + perfil);
    }

    @Test
    @DisplayName("Produção não parte com a tela da entrada de teste")
    void producaoRecusa() {
        servidor("prod", google().authorizationUri(FALSO + "/auth").build()).run(c ->
                assertThat(c).getFailure().rootCause().hasMessageContaining("https"));
    }

    @Test
    @DisplayName("A fumaça de produção, que troca só os endereços internos, continua partindo")
    void fumacaContinuaPartindo() {
        servidor("prod", google().tokenUri(FALSO + "/token").userInfoUri(FALSO + "/userinfo").build())
                .run(c -> assertThat(c).hasNotFailed());
    }

    @Test
    @DisplayName("Produção parte com o Google de verdade")
    void producaoAceitaGoogle() {
        servidor("prod", google().build()).run(c -> assertThat(c).hasNotFailed());
    }

    @Test
    @DisplayName("Desenvolvimento aceita a entrada de teste")
    void desenvolvimentoAceita() {
        servidor("dev", google().authorizationUri(FALSO + "/auth").build()).run(c -> assertThat(c).hasNotFailed());
    }
}
