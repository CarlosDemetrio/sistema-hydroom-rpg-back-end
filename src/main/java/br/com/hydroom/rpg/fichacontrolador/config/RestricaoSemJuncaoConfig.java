package br.com.hydroom.rpg.fichacontrolador.config;

import org.hibernate.cache.spi.access.EntityDataAccess;
import org.hibernate.cache.spi.access.NaturalIdDataAccess;
import org.hibernate.mapping.PersistentClass;
import org.hibernate.metamodel.spi.RuntimeModelCreationContext;
import org.hibernate.persister.entity.EntityPersister;
import org.hibernate.persister.entity.SingleTableEntityPersister;
import org.hibernate.persister.internal.PersisterClassResolverInitiator;
import org.hibernate.persister.internal.StandardPersisterClassResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Mantém {@code x.associacao.id} lendo a coluna da própria linha, como até o Hibernate 7.2.
 *
 * <p>Desde o 7.4.8 (HHH-20806), se o pai tem {@code @SQLRestriction}, {@code associacao.id} vira junção com o
 * pai. Como toda entidade nossa esconde os apagados assim, a linha com pai nulo ou apagado sumiria da
 * consulta: ficha sem raça fora da lista, nome de pasta repetido aceito, Mestre sem reativar o jogo.
 * O Hibernate não tem opção para isso.</p>
 *
 * <p>O filtro de apagados continua igual. Quem avisa se uma versão nova deixar de respeitar esta classe é o
 * {@code AssociacaoSemJuncaoIntegrationTest}; o Hibernate 8 mudou esse trecho.</p>
 */
@Configuration(proxyBeanMethods = false)
public class RestricaoSemJuncaoConfig {

    @Bean
    HibernatePropertiesCustomizer restricaoSemJuncao() {
        return propriedades -> propriedades.putIfAbsent(PersisterClassResolverInitiator.IMPL_NAME, new Resolvedor());
    }

    static class Resolvedor extends StandardPersisterClassResolver {
        @Override
        public Class<? extends EntityPersister> singleTableEntityPersister() {
            return PersisterSemJuncao.class;
        }
    }

    /** Pública, com este construtor: o Hibernate a cria por reflexão. */
    public static class PersisterSemJuncao extends SingleTableEntityPersister {

        public PersisterSemJuncao(PersistentClass entidade, EntityDataAccess cache, NaturalIdDataAccess cacheNatural,
                                  RuntimeModelCreationContext contexto) {
            super(entidade, cache, cacheNatural, contexto);
        }

        /** O Hibernate só pergunta isto para decidir a junção; quem aplica o filtro não passa por aqui. */
        @Override
        public boolean hasWhereRestrictions() {
            return false;
        }
    }
}
