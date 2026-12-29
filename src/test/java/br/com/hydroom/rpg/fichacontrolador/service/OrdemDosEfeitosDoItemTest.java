package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemEfeitoRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/** O H2 devolve na ordem certa mesmo sem pedir; o PostgreSQL não. Por isso o que se confere é o SQL. */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.session_factory.statement_inspector="
        + "br.com.hydroom.rpg.fichacontrolador.service.OrdemDosEfeitosDoItemTest$Sql")
@Transactional
@ActiveProfiles("test")
@DisplayName("Ordem dos efeitos do item")
class OrdemDosEfeitosDoItemTest {

    public static class Sql implements StatementInspector {
        static final List<String> ENVIADO = new CopyOnWriteArrayList<>();

        @Override
        public String inspect(String sql) {
            ENVIADO.add(sql);
            return sql;
        }
    }

    @Autowired private EntityManager entityManager;
    @Autowired private ItemEfeitoRepository efeitos;

    @Test
    @DisplayName("A leitura dos efeitos pede a ordem ao banco")
    void pedeAOrdem() {
        Sql.ENVIADO.clear();

        entityManager.createQuery("select i from ItemConfig i left join fetch i.efeitos", ItemConfig.class)
                .getResultList();

        assertThat(Sql.ENVIADO).anySatisfy(sql -> assertThat(sql).containsPattern("order by \\w+\\.id"));
    }

    @Test
    @DisplayName("A leitura do que o exemplar dá pede a ordem ao banco")
    void pedeAOrdemDasDadivas() {
        Sql.ENVIADO.clear();

        entityManager.createQuery("select i from FichaItem i left join fetch i.dadivas", FichaItem.class)
                .getResultList();

        assertThat(Sql.ENVIADO).anySatisfy(sql -> assertThat(sql).containsPattern("order by \\w+\\.id"));
    }

    @Test
    @DisplayName("A exportação pede os efeitos em ordem")
    void pedeAOrdemNaExportacao() {
        Sql.ENVIADO.clear();

        efeitos.findByItemConfigId(1L);

        assertThat(Sql.ENVIADO).anySatisfy(sql -> assertThat(sql).containsPattern("order by \\w+\\.id"));
    }
}
