package br.com.hydroom.rpg.fichacontrolador.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Em produção o login volta para este endereço: sem ele o servidor não parte, em vez de mandar a pessoa a outro site. */
@Component
@Profile("prod")
public class EnderecoDoSite {

    public EnderecoDoSite(@Value("${app.frontend.url}") String endereco) {
        if (endereco.isBlank()) {
            throw new IllegalStateException(
                    "Falta a variável FRONTEND_URL: o endereço do site, por exemplo https://meu-site.com.br");
        }
    }
}
