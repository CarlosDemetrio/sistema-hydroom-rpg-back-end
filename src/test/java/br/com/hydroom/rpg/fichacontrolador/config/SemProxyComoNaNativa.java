package br.com.hydroom.rpg.fichacontrolador.config;

import org.hibernate.boot.registry.StandardServiceInitiator;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.bytecode.internal.none.BytecodeProviderImpl;
import org.hibernate.bytecode.spi.BytecodeProvider;
import org.hibernate.service.spi.ServiceContributor;
import org.hibernate.service.spi.ServiceRegistryImplementor;

import java.util.Map;

/**
 * Com {@code -Dsimular.nativa=true}, o Hibernate dos testes fica como na imagem nativa: sem gerar proxy.
 * Usar junto com as entidades aprimoradas, para achar o problema na JVM:
 * {@code ./mvnw clean test -Pnative -Dsimular.nativa=true}. Sem a opção, não faz nada.
 */
public class SemProxyComoNaNativa implements ServiceContributor {

    @Override
    public void contribute(StandardServiceRegistryBuilder registro) {
        if (!Boolean.getBoolean("simular.nativa")) {
            return;
        }
        registro.addInitiator(new StandardServiceInitiator<BytecodeProvider>() {
            @Override
            public BytecodeProvider initiateService(Map<String, Object> valores, ServiceRegistryImplementor servicos) {
                return new BytecodeProviderImpl();
            }

            @Override
            public Class<BytecodeProvider> getServiceInitiated() {
                return BytecodeProvider.class;
            }
        });
    }
}
