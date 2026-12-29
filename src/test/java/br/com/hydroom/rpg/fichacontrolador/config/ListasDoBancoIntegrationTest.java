package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.config.ListasDoBancoMigration.ColunaDeLista;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Listas do banco - entidades do sistema")
class ListasDoBancoIntegrationTest {

    @Autowired
    ListasDoBancoMigration migracao;
    @Autowired
    EntityManagerFactory entityManagerFactory;
    @Autowired
    DataSource dataSource;

    @Test
    @DisplayName("Todo enum gravado como texto nas entidades é acompanhado, inclusive a situação da conta")
    void todasAsColunasDoSistema() {
        var metamodelo = entityManagerFactory.getMetamodel();
        // Entidades e embutidos: o enum de uma lista de embutidos também vira coluna
        long anotadas = Stream.concat(metamodelo.getEntities().stream(), metamodelo.getEmbeddables().stream())
                .flatMap(e -> Arrays.stream(e.getJavaType().getDeclaredFields()))
                .filter(f -> f.isAnnotationPresent(Enumerated.class)
                        && f.getAnnotation(Enumerated.class).value() == EnumType.STRING)
                .count();

        assertThat(anotadas).isPositive();
        assertThat(migracao.colunas()).hasSize((int) anotadas)
                .contains(new ColunaDeLista("usuarios", "status",
                        Arrays.stream(UsuarioStatus.values()).map(Enum::name).toList()));
        // O banco já criado passa a aceitar o efeito de carga
        assertThat(migracao.colunas()).anySatisfy(c -> {
            assertThat(c.tabela()).isEqualTo("item_efeitos");
            assertThat(c.coluna()).isEqualTo("tipo_efeito");
            assertThat(c.valores()).contains("BONUS_CARGA");
        });
        // E o requisito por bônus
        assertThat(migracao.colunas()).anySatisfy(c -> {
            assertThat(c.tabela()).isEqualTo("vantagem_pre_requisitos");
            assertThat(c.coluna()).isEqualTo("tipo");
            assertThat(c.valores()).contains("BONUS");
        });
    }

    /** Só com PostgreSQL (SPRING_DATASOURCE_URL apontando para um banco descartável). */
    @Test
    @EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL", matches = "jdbc:postgresql:.+")
    @DisplayName("PostgreSQL: banco já criado, com a lista velha de requisitos, passa a aceitar BONUS")
    void bancoAntigoAceitaBonus() {
        var jdbc = new JdbcTemplate(dataSource);
        var restricoes = "SELECT conname || ' ' || pg_get_constraintdef(oid) FROM pg_constraint "
                + "WHERE conrelid = 'vantagem_pre_requisitos'::regclass AND contype = 'c'";
        jdbc.queryForList("SELECT conname FROM pg_constraint WHERE contype = 'c' "
                        + "AND conrelid = 'vantagem_pre_requisitos'::regclass", String.class)
                .forEach(nome -> jdbc.execute("ALTER TABLE vantagem_pre_requisitos DROP CONSTRAINT \"" + nome + "\""));
        jdbc.execute("ALTER TABLE vantagem_pre_requisitos ADD CONSTRAINT velha_ck CHECK (tipo IN ('VANTAGEM','NIVEL'))");

        migracao.afterSingletonsInstantiated();

        assertThat(jdbc.queryForList(restricoes, String.class)).singleElement().asString().contains("'BONUS'");
        assertThat(jdbc.queryForObject("SELECT version()", String.class)).startsWith("PostgreSQL 18");
    }
}
