package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.LazyInitializationBeanFactoryPostProcessor;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Login de teste fora da produção")
class LoginSoPeloGoogleTest {

    private static final String FALSO = "http://google-falso:8399";
    private static final String NA_MAQUINA = "http://127.0.0.1:9999";

    private static ClientRegistration.Builder google() {
        return CommonOAuth2Provider.GOOGLE.getBuilder("google").clientId("qa").clientSecret("qa");
    }

    private static ApplicationContextRunner servidor(String perfil, ClientRegistration... registros) {
        return new ApplicationContextRunner()
                .withBean(ClientRegistrationRepository.class, () -> new InMemoryClientRegistrationRepository(registros))
                .withUserConfiguration(LoginSoPeloGoogle.class)
                .withPropertyValues("spring.profiles.active=" + perfil);
    }

    private static void recusa(ApplicationContextRunner servidor) {
        servidor.run(c -> assertThat(c).getFailure().rootCause().hasMessageContaining("Google"));
    }

    @Test
    @DisplayName("Produção não parte com a entrada de teste inteira")
    void entradaDeTeste() {
        recusa(servidor("prod", google().authorizationUri(FALSO + "/auth")
                .tokenUri(FALSO + "/token").userInfoUri(FALSO + "/userinfo").build()));
    }

    @Test
    @DisplayName("Nem só com token e dados do usuário falsos")
    void soEnderecosInternos() {
        recusa(servidor("prod", google().tokenUri(FALSO + "/token").build()));
        recusa(servidor("prod", google().userInfoUri(FALSO + "/userinfo").build()));
    }

    @Test
    @DisplayName("Nem com uma tela falsa em https")
    void telaFalsaEmHttps() {
        recusa(servidor("prod", google().authorizationUri("https://falso.test/auth").build()));
        recusa(servidor("prod", google().authorizationUri(NA_MAQUINA + "/auth").build()));
    }

    @Test
    @DisplayName("Nem com um segundo provedor ao lado do Google")
    void segundoProvedor() {
        var outro = google().registrationId("outro").tokenUri(FALSO + "/token").build();
        recusa(servidor("prod", google().build(), outro));
    }

    @Test
    @DisplayName("Nem com a criação preguiçosa de componentes")
    void criacaoPreguicosa() {
        recusa(servidor("prod", google().tokenUri(FALSO + "/token").authorizationUri(FALSO + "/auth").build())
                .withBean(LazyInitializationBeanFactoryPostProcessor.class));
    }

    @Test
    @DisplayName("A fumaça de produção, com token e dados na própria máquina, continua partindo")
    void fumacaContinuaPartindo() {
        servidor("prod", google().tokenUri(NA_MAQUINA + "/token").userInfoUri(NA_MAQUINA + "/userinfo").build())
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
