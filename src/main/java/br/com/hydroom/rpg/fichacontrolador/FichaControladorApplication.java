package br.com.hydroom.rpg.fichacontrolador;

import br.com.hydroom.rpg.fichacontrolador.config.RepassadoresConfiaveis;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.SimpleCommandLinePropertySource;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.oauth2.server.authorization.autoconfigure.servlet.OAuth2AuthorizationServerJwtAutoConfiguration;

// Sem ela não nasce um par de chaves de assinatura a cada subida: os tokens das IAs são opacos
@SpringBootApplication(exclude = OAuth2AuthorizationServerJwtAutoConfiguration.class)
public class FichaControladorApplication {

    public static void main(String[] args) {
        // Antes de qualquer consulta de nome: depois dela a validade do cache não muda mais
        RepassadoresConfiaveis.ajustarCacheDeDns(new SimpleCommandLinePropertySource(args)
                .getProperty("app.proxy.confiaveis"));
        RepassadoresConfiaveis.ajustarCacheDeDns(System.getProperty("app.proxy.confiaveis",
                System.getenv("APP_PROXY_CONFIAVEIS")));
        SpringApplication.run(FichaControladorApplication.class, args);
    }

}
