package br.com.hydroom.rpg.fichacontrolador;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.oauth2.server.authorization.autoconfigure.servlet.OAuth2AuthorizationServerJwtAutoConfiguration;

// Sem ela não nasce um par de chaves de assinatura a cada subida: os tokens das IAs são opacos
@SpringBootApplication(exclude = OAuth2AuthorizationServerJwtAutoConfiguration.class)
public class FichaControladorApplication {

    public static void main(String[] args) {
        SpringApplication.run(FichaControladorApplication.class, args);
    }

}
