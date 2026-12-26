package br.com.hydroom.rpg.fichacontrolador.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OneToOne;
import jakarta.persistence.metamodel.EmbeddableType;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.ManagedType;
import jakarta.persistence.metamodel.SingularAttribute;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guarda a leitura de {@code associacao.id} em toda consulta do projeto, inclusive nas que ainda vão nascer.
 *
 * <p>O Hibernate decide por associação, e não por consulta, se {@code x.associacao.id} sai da coluna da própria
 * linha ou de uma junção com o pai. Com a junção, a linha de pai apagado some e {@code associacao is null}
 * deixa de achar quem tem pai apagado. Por isso o teste passa por todas as associações do modelo.</p>
 */
@SpringBootTest(properties =
        "spring.jpa.properties.hibernate.session_factory.statement_inspector="
                + "br.com.hydroom.rpg.fichacontrolador.config.AssociacaoSemJuncaoIntegrationTest$Escuta")
@ActiveProfiles("test")
@Transactional(readOnly = true)
@DisplayName("associacao.id lê a coluna da própria linha, sem junção que esconda o pai apagado")
class AssociacaoSemJuncaoIntegrationTest {

    /** Guarda o último SQL desta thread. */
    public static class Escuta implements StatementInspector {
        private static final ThreadLocal<String> ULTIMO = new ThreadLocal<>();

        @Override
        public String inspect(String sql) {
            ULTIMO.set(sql);
            return sql;
        }
    }

    private record Associacao(String entidade, String caminho, String id) {
    }

    @Autowired
    private EntityManagerFactory fabrica;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("Nenhuma associação do modelo faz junção em .id, em 'is null' nem no select")
    void nenhumaAssociacaoFazJuncao() {
        List<Associacao> associacoes = new ArrayList<>();
        for (EntityType<?> entidade : fabrica.getMetamodel().getEntities()) {
            juntar(entidade, entidade.getName(), "", associacoes);
        }
        assertThat(associacoes).as("associações achadas no modelo")
                .extracting(Associacao::entidade, Associacao::caminho)
                .contains(org.assertj.core.groups.Tuple.tuple("AnotacaoPasta", "pastaPai"),
                        org.assertj.core.groups.Tuple.tuple("JogoParticipante", "jogo"))
                .hasSizeGreaterThan(80);

        List<String> comJuncao = new ArrayList<>();
        for (Associacao a : associacoes) {
            conferir("select count(*) from " + a.entidade + " e where e." + a.caminho + "." + a.id + " = 0", comJuncao);
            conferir("select count(*) from " + a.entidade + " e where e." + a.caminho + " is null", comJuncao);
            conferir("select e." + a.caminho + "." + a.id + " from " + a.entidade + " e", comJuncao);
        }
        assertThat(comJuncao)
                .as("consultas em que o pai apagado some do resultado; ver RestricaoSemJuncaoConfig")
                .isEmpty();
    }

    private void conferir(String jpql, List<String> comJuncao) {
        Escuta.ULTIMO.remove();
        entityManager.createQuery(jpql, Object.class).setMaxResults(1).getResultList();
        String sql = Escuta.ULTIMO.get();
        assertThat(sql).as("SQL de %s", jpql).isNotNull();
        if (sql.toLowerCase().contains(" join ")) {
            comJuncao.add(jpql + "  ->  " + sql);
        }
    }

    private void juntar(ManagedType<?> tipo, String entidade, String prefixo, List<Associacao> achadas) {
        for (SingularAttribute<?, ?> atributo : tipo.getSingularAttributes()) {
            String caminho = prefixo + atributo.getName();
            if (atributo.getType() instanceof EmbeddableType<?> embutido) {
                juntar(embutido, entidade, caminho + ".", achadas);
            } else if (atributo.isAssociation() && !ladoSemChave(atributo)
                    && atributo.getType() instanceof EntityType<?> pai && pai.hasSingleIdAttribute()) {
                achadas.add(new Associacao(entidade, caminho, pai.getId(pai.getIdType().getJavaType()).getName()));
            }
        }
    }

    /** No lado {@code mappedBy} a chave mora na outra tabela: ali a junção é natural. */
    private static boolean ladoSemChave(SingularAttribute<?, ?> atributo) {
        OneToOne umParaUm = atributo.getJavaMember() instanceof Field campo ? campo.getAnnotation(OneToOne.class) : null;
        return umParaUm != null && !umParaUm.mappedBy().isEmpty();
    }
}
