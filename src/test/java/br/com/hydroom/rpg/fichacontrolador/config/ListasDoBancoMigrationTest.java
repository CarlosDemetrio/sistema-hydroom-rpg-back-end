package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.config.ListasDoBancoMigration.ColunaDeLista;
import br.com.hydroom.rpg.listasdeteste.Exemplo.Parte;
import br.com.hydroom.rpg.listasdeteste.Exemplo.Peca;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Listas do banco acompanham os enums do código")
class ListasDoBancoMigrationTest {

    private static final List<String> CORES = List.of("AZUL", "VERDE", "ROXO");

    private static SessionFactory fabrica(String url, String usuario, String senha) {
        return new Configuration().addAnnotatedClass(Peca.class).addAnnotatedClass(Parte.class)
                .setProperty("hibernate.connection.url", url)
                .setProperty("hibernate.connection.username", usuario)
                .setProperty("hibernate.connection.password", senha)
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .buildSessionFactory();
    }

    @Test
    @DisplayName("Acha coluna própria, herdada, embutida, de coleção e de chave de mapa; ordinal fica fora")
    void achaTodasAsColunas() {
        try (var fabrica = fabrica("jdbc:h2:mem:listas", "sa", "")) {
            assertThat(new ListasDoBancoMigration(null, fabrica).colunas()).containsExactlyInAnyOrder(
                    new ColunaDeLista("peca_teste", "cor", CORES),
                    new ColunaDeLista("peca_teste", "cor_herdada", CORES),
                    new ColunaDeLista("peca_teste", "cor_embutida", CORES),
                    new ColunaDeLista("peca_teste_cores", "cor_lista", CORES),
                    new ColunaDeLista("peca_teste_mapa", "cor_chave", CORES));
        }
    }

    @Test
    @DisplayName("Fora do PostgreSQL a subida segue sem mexer em nada")
    void outroBanco() {
        var banco = new DriverManagerDataSource("jdbc:h2:mem:listas2;DB_CLOSE_DELAY=-1", "sa", "");
        try (var fabrica = fabrica(banco.getUrl(), "sa", "")) {
            assertThatCode(() -> new ListasDoBancoMigration(banco, fabrica).afterSingletonsInstantiated())
                    .doesNotThrowAnyException();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CHECK (((status)::text = ANY ((ARRAY['A'::character varying, 'B''C'::character varying])::text[])))",
            // Mesma lista depois de uma cópia de segurança restaurada
            "CHECK (((status)::text = ANY (ARRAY[('A'::character varying)::text, ('B''C'::character varying)::text])))",
            "CHECK ((status = ANY (ARRAY['A'::text, 'B''C'::text])))",
            "CHECK (((status)::text = ANY ((ARRAY['A'::character varying, 'B''C'::character varying])::text[]))) NOT VALID"
    })
    @DisplayName("Lê a lista em todas as formas que o PostgreSQL escreve")
    void leLista(String definicao) {
        assertThat(ListasDoBancoMigration.valoresDaLista(definicao, "status")).contains(List.of("A", "B'C"));
    }

    @Test
    @DisplayName("Lista de um valor só também é lista")
    void listaDeUm() {
        assertThat(ListasDoBancoMigration.valoresDaLista("CHECK (((status)::text = 'A'::text))", "status"))
                .contains(List.of("A"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CHECK (((status >= 1) AND (status <= 10)))",
            "CHECK (((status)::text <> 'A'::text))",
            "CHECK (((status)::text <> ALL ((ARRAY['A'::character varying, 'B'::character varying])::text[])))",
            "CHECK ((((status)::text = ANY ((ARRAY['A'::character varying])::text[])) AND (length((status)::text) > 1)))",
            "CHECK ((upper((status)::text) = ANY (ARRAY['A'::text, 'B'::text])))",
            "CHECK (((outra)::text = ANY ((ARRAY['A'::character varying])::text[])))"
    })
    @DisplayName("O que não é lista daquela coluna não é reconhecido")
    void naoELista(String definicao) {
        assertThat(ListasDoBancoMigration.valoresDaLista(definicao, "status")).isEmpty();
    }

    /** Só com um PostgreSQL à mão: LISTAS_PG_URL=jdbc:postgresql://... (usuário e senha na própria URL). */
    @Test
    @EnabledIfEnvironmentVariable(named = "LISTAS_PG_URL", matches = ".+")
    @DisplayName("PostgreSQL: alarga a lista velha, guarda valor antigo e não toca nas outras restrições")
    void postgres() {
        var banco = new DriverManagerDataSource(System.getenv("LISTAS_PG_URL"));
        var jdbc = new JdbcTemplate(banco);
        try (var fabrica = fabrica(banco.getUrl(), "", "")) {
            for (var c : List.of("peca_teste.cor", "peca_teste.cor_herdada", "peca_teste.cor_embutida",
                    "peca_teste_cores.cor_lista", "peca_teste_mapa.cor_chave")) {
                var tabela = c.split("\\.")[0];
                var coluna = c.split("\\.")[1];
                jdbc.execute("ALTER TABLE " + tabela + " DROP CONSTRAINT IF EXISTS " + tabela + "_" + coluna + "_check");
                jdbc.execute("ALTER TABLE " + tabela + " ADD CONSTRAINT \"Velha " + coluna + "\" CHECK ("
                        + coluna + " IN ('AZUL','ANTIGA'))");
            }
            jdbc.execute("ALTER TABLE peca_teste ADD CONSTRAINT faixa_ck CHECK (faixa BETWEEN 1 AND 10)");
            jdbc.execute("ALTER TABLE peca_teste ADD CONSTRAINT composta_ck CHECK (cor <> 'AZUL' OR faixa > 2)");
            jdbc.execute("ALTER TABLE peca_teste ADD CONSTRAINT tamanho_ck CHECK (length(cor) > 3)");
            jdbc.update("INSERT INTO peca_teste (id, cor, faixa) VALUES (1, 'ANTIGA', 5)");
            var outras = "SELECT conname || oid || pg_get_constraintdef(oid) FROM pg_constraint"
                    + " WHERE conname NOT LIKE 'Velha%' ORDER BY 1";
            var todas = "SELECT conname || oid || pg_get_constraintdef(oid) FROM pg_constraint ORDER BY 1";
            var antes = jdbc.queryForList(outras, String.class);
            var migracao = new ListasDoBancoMigration(banco, fabrica);
            assertThatThrownBy(() -> jdbc.update("INSERT INTO peca_teste (id, cor) VALUES (2, 'ROXO')"));

            migracao.afterSingletonsInstantiated();

            jdbc.update("INSERT INTO peca_teste (id, cor, cor_herdada, cor_embutida) VALUES (2, 'ROXO', 'ROXO', 'ROXO')");
            jdbc.update("INSERT INTO peca_teste (id, cor) VALUES (3, 'ANTIGA')");
            jdbc.update("INSERT INTO peca_teste_cores VALUES (2, 'ROXO')");
            jdbc.update("INSERT INTO peca_teste_mapa (peca_id, quantidade, cor_chave) VALUES (2, 1, 'ROXO')");
            assertThatThrownBy(() -> jdbc.update("INSERT INTO peca_teste (id, cor) VALUES (4, 'INVENTADA')"));
            assertThat(jdbc.queryForList(outras, String.class)).isEqualTo(antes);

            // Mesmos números internos: a segunda subida não recria nada
            var depois = jdbc.queryForList(todas, String.class);
            migracao.afterSingletonsInstantiated();
            assertThat(jdbc.queryForList(todas, String.class)).isEqualTo(depois);
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LISTAS_PG_URL", matches = ".+")
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("PostgreSQL: espera a trava consultiva de outra partida e tabela ocupada, e conta as falhas")
    void postgresOcupado(CapturedOutput log) throws Exception {
        var banco = new DriverManagerDataSource(System.getenv("LISTAS_PG_URL"));
        var jdbc = new JdbcTemplate(banco);
        try (var fabrica = fabrica(banco.getUrl(), "", ""); var outra = banco.getConnection();
             var comando = outra.createStatement()) {
            jdbc.execute("ALTER TABLE peca_teste DROP CONSTRAINT IF EXISTS peca_teste_cor_check");
            jdbc.execute("ALTER TABLE peca_teste ADD CONSTRAINT cor_velha CHECK (cor IN ('AZUL'))");
            var migracao = new ListasDoBancoMigration(banco, fabrica);
            ReflectionTestUtils.setField(migracao, "esperaMs", 200);
            outra.setAutoCommit(false);

            // Tabela presa o tempo todo: desiste depois de cinco tentativas e diz quantas falharam
            comando.execute("LOCK TABLE peca_teste IN ACCESS SHARE MODE");
            migracao.afterSingletonsInstantiated();
            assertThat(log).contains("0 alterada(s), 1 com falha");
            outra.rollback();

            // Outra partida com a trava: espera ela terminar, em vez de ler antes da hora
            comando.execute("SELECT pg_advisory_xact_lock(" + ReflectionTestUtils.getField(migracao, "TRAVA") + ")");
            var partida = Thread.ofVirtual().start(migracao::afterSingletonsInstantiated);
            assertThat(partida.join(Duration.ofMillis(500))).as("ainda esperando").isFalse();
            outra.rollback();
            partida.join();
            assertThat(log).contains("1 alterada(s), 0 com falha");
            jdbc.update("INSERT INTO peca_teste (id, cor) VALUES (9, 'ROXO')");
        }
    }
}
