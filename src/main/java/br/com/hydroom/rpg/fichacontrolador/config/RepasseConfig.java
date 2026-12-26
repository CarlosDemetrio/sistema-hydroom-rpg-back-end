package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.filter.RepasseDaListaFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.cloud.CloudPlatform;
import org.springframework.boot.web.server.ForwardedRequestHeaders;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.boot.web.server.autoconfigure.servlet.ForwardedHeaderFilterCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.web.filter.ForwardedHeaderFilter;

/** Só existe com {@code app.proxy.confiaveis} preenchida; sem ela vale o que o Spring Boot monta. */
@Configuration
@ConditionalOnExpression("'${app.proxy.confiaveis:}'.trim() != ''")
public class RepasseConfig {

    @Bean
    FilterRegistrationBean<ForwardedHeaderFilter> repasseDaLista(
            Environment ambiente, ServerProperties servidor,
            ObjectProvider<ForwardedHeaderFilterCustomizer> ajustes) {
        exigirRepassePeloFiltro(ambiente, servidor);
        var confiaveis = new RepassadoresConfiaveis(
                RepassadoresConfiaveis.nomes(ambiente.getProperty("app.proxy.confiaveis")));
        ForwardedHeaderFilter filtro = new RepasseDaListaFilter(confiaveis,
                comoOdoBoot(servidor, ajustes), comoOdoBoot(servidor, ajustes));
        var registro = new FilterRegistrationBean<>(filtro);
        registro.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ASYNC, DispatcherType.ERROR);
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }

    /** O repasse do Tomcat trocaria o endereço antes deste filtro. */
    private static void exigirRepassePeloFiltro(Environment ambiente, ServerProperties servidor) {
        var estrategia = servidor.getForwardHeadersStrategy();
        CloudPlatform nuvem = CloudPlatform.getActive(ambiente);
        boolean peloTomcat = estrategia == ServerProperties.ForwardHeadersStrategy.NATIVE
                || estrategia == null && nuvem != null && nuvem.isUsingForwardHeaders();
        if (peloTomcat) {
            throw new IllegalStateException(
                    "Com app.proxy.confiaveis, use server.forward-headers-strategy=framework");
        }
    }

    private static ForwardedHeaderFilter comoOdoBoot(ServerProperties servidor,
                                                     ObjectProvider<ForwardedHeaderFilterCustomizer> ajustes) {
        var repasse = servidor.getRequest().getHeader().getForwarded();
        var filtro = new ForwardedHeaderFilter(repasse.getNaming() == ForwardedRequestHeaders.Naming.RFC_7239);
        filtro.setUseForwardedPrefix(repasse.isUsePrefix());
        ajustes.ifAvailable(ajuste -> ajuste.customize(filtro));
        return filtro;
    }
}
