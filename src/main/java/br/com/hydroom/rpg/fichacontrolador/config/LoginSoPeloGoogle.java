package br.com.hydroom.rpg.fichacontrolador.config;

import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Objects;

/**
 * Em produção o login só fala com o Google, senão o servidor não parte: um provedor falso (como o de
 * compose.teste.yaml) deixaria qualquer um entrar como administrador. Token e dados do usuário também
 * podem estar na própria máquina (127.0.0.1), que é o que a fumaça de teste-nativo.yml usa.
 */
@Component
@Profile("prod")
@Lazy(false)
public class LoginSoPeloGoogle {

    public LoginSoPeloGoogle(ClientRegistrationRepository registros) {
        // O repositório padrão do Spring é percorrível: um que não seja não parte, por não dar para conferir
        for (Object registro : (Iterable<?>) registros) {
            var provedor = ((ClientRegistration) registro).getProviderDetails();
            if (!telaDoGoogle(provedor.getAuthorizationUri())
                    || !servicoDoGoogle(provedor.getTokenUri())
                    || !servicoDoGoogle(provedor.getUserInfoEndpoint().getUri())) {
                throw new IllegalStateException(
                        "Em produção o login só pode usar os endereços do Google: a entrada de teste não vale aqui");
            }
        }
    }

    private static boolean telaDoGoogle(String endereco) {
        var uri = URI.create(Objects.toString(endereco, ""));
        return "https".equals(uri.getScheme()) && "accounts.google.com".equals(uri.getHost());
    }

    private static boolean servicoDoGoogle(String endereco) {
        var uri = URI.create(Objects.toString(endereco, ""));
        var maquina = Objects.toString(uri.getHost(), "");
        return "127.0.0.1".equals(maquina)
                || "https".equals(uri.getScheme()) && maquina.endsWith(".googleapis.com");
    }
}
