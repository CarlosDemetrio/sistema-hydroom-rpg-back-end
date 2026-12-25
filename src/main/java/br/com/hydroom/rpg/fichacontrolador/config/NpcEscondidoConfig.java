package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.service.NpcEscondido;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.security.authorization.method.AuthorizationInterceptorsOrder;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

/**
 * Aplica {@link NpcEscondido} a toda rota {@code /api/v1/fichas/{id}/...}, inclusive às futuras.
 *
 * <p>Roda depois do {@code @PreAuthorize} e da validação do corpo, como a busca da ficha nos
 * services: antes deles, o NPC escondido daria 404 onde a ficha inexistente dá 403 ou 400.</p>
 */
@Configuration
public class NpcEscondidoConfig {

    private static final String ROTAS_DE_FICHA = "/api/v1/fichas/{";

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor npcEscondidoAdvisor(ObjectProvider<NpcEscondido> guarda) {
        MethodInterceptor conferir = chamada -> {
            Long fichaId = fichaDaRota();
            if (fichaId != null) {
                guarda.getObject().recusar(fichaId);
            }
            return chamada.proceed();
        };
        var advisor = new DefaultPointcutAdvisor(
                new AnnotationMatchingPointcut(RestController.class, true), conferir);
        advisor.setOrder(AuthorizationInterceptorsOrder.PRE_AUTHORIZE.getOrder() + 1);
        return advisor;
    }

    private static Long fichaDaRota() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos)) {
            return null;
        }
        var pedido = atributos.getRequest();
        if (!(pedido.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE) instanceof String padrao)
                || !padrao.startsWith(ROTAS_DE_FICHA)
                || !(pedido.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)
                        instanceof Map<?, ?> variaveis)) {
            return null;
        }
        String nome = padrao.substring(ROTAS_DE_FICHA.length(), padrao.indexOf('}', ROTAS_DE_FICHA.length()));
        return Long.valueOf((String) variaveis.get(nome));
    }
}
