package br.com.hydroom.rpg.fichacontrolador.config;

import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;

/**
 * Em produção a tela onde a pessoa escolhe a conta precisa ser https, senão o servidor não parte:
 * a entrada de teste (compose.teste.yaml) a serve por http e deixaria qualquer um entrar como administrador.
 * Os endereços internos ficam de fora: a fumaça de teste-nativo.yml os troca por um provedor local.
 */
@Component
@Profile("prod")
public class LoginSoPeloGoogle {

    public LoginSoPeloGoogle(ClientRegistrationRepository registros) {
        var tela = registros.findByRegistrationId("google").getProviderDetails().getAuthorizationUri();
        if (!tela.startsWith("https://")) {
            throw new IllegalStateException(
                    "Em produção o endereço de autorização precisa ser https: a entrada de teste não vale aqui");
        }
    }
}
