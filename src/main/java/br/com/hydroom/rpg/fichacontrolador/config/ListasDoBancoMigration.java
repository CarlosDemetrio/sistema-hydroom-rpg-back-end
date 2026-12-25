package br.com.hydroom.rpg.fichacontrolador.config;

import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.metamodel.mapping.SelectableConsumer;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Alarga as restrições de lista (CHECK coluna IN (...)) que o Hibernate cria para enum gravado como texto.
 * O {@code ddl-auto=update} nunca as atualiza: sem isto, valor novo no enum é recusado pelo banco já criado.
 *
 * <p>Só no PostgreSQL. Os valores antigos continuam aceitos e nenhuma outra restrição é tocada.</p>
 *
 * <p>Roda com o schema pronto e antes de o servidor abrir a porta. Um {@code ApplicationRunner}, como o
 * {@link ConstraintMigrationRunner}, só roda com a porta já aberta e sem ordem certa em relação aos outros.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ListasDoBancoMigration implements SmartInitializingSingleton {

    private static final Pattern TEXTO = Pattern.compile("'((?:[^']|'')*)'");
    private static final Pattern CONVERSAO =
            Pattern.compile("::(character varying|character|bpchar|text)(\\(\\d+\\))?(\\[])?");
    private static final String NAO_VALIDADA = " NOT VALID";

    /** Restrições de uma coluna só; o próprio banco devolve os nomes já prontos para o comando. */
    private static final String RESTRICOES_DA_COLUNA = """
            SELECT c.conrelid::regclass::text, quote_ident(c.conname), quote_ident(a.attname),
                   pg_get_constraintdef(c.oid)
              FROM pg_constraint c
              JOIN pg_attribute a ON a.attrelid = c.conrelid AND c.conkey = ARRAY[a.attnum]
             WHERE c.contype = 'c' AND c.conrelid = to_regclass(?) AND a.attname = (parse_ident(?))[1]
             ORDER BY c.conname
            """;

    /** Número qualquer, só nosso, da trava consultiva. */
    private static final long TRAVA = 470_050L;
    private static final int TENTATIVAS = 5;
    private static final String TRAVA_OCUPADA = "55P03";

    /** Quanto cada tentativa espera por uma trava. */
    private int esperaMs = 5_000;

    private final DataSource dataSource;
    private final EntityManagerFactory entityManagerFactory;

    record ColunaDeLista(String tabela, String coluna, List<String> valores) {
    }

    private record Restricao(String tabela, String nome, String coluna, String definicao) {
    }

    @Override
    public void afterSingletonsInstantiated() {
        try (var conexao = dataSource.getConnection()) {
            if (!"PostgreSQL".equals(conexao.getMetaData().getDatabaseProductName())) {
                return;
            }
            conexao.setAutoCommit(false);
            int alargadas = 0;
            int falhas = 0;
            for (var coluna : colunas()) {
                try {
                    alargadas += acompanhar(conexao, coluna);
                } catch (SQLException e) {
                    falhas++;
                    log.error("Lista de {}.{} NÃO alargada: o banco pode recusar algum destes valores {}",
                            coluna.tabela(), coluna.coluna(), coluna.valores(), e);
                }
            }
            log.info("Listas do banco conferidas: {} alterada(s), {} com falha", alargadas, falhas);
        } catch (Exception e) {
            log.error("Listas do banco NÃO conferidas: valor novo de enum pode ser recusado ao gravar", e);
        }
    }

    /**
     * Uma transação por coluna: a falha de uma não impede as outras. Espera pouco e tenta de novo, porque
     * quem fica na fila por uma tabela também segura a versão que está no ar.
     */
    private int acompanhar(Connection conexao, ColunaDeLista coluna) throws SQLException {
        for (int tentativa = 1; ; tentativa++) {
            try {
                return conferir(conexao, coluna);
            } catch (SQLException e) {
                conexao.rollback();
                if (tentativa == TENTATIVAS || !TRAVA_OCUPADA.equals(e.getSQLState())) {
                    throw e;
                }
                log.warn("Lista de {}.{}: banco ocupado, tentativa {} de {}",
                        coluna.tabela(), coluna.coluna(), tentativa, TENTATIVAS);
            }
        }
    }

    private int conferir(Connection conexao, ColunaDeLista coluna) throws SQLException {
        try (var comando = conexao.createStatement()) {
            comando.execute("SET LOCAL lock_timeout = " + esperaMs);
            // Antes de ler: duas partidas juntas não decidem pela mesma lista velha
            comando.execute("SELECT pg_advisory_xact_lock(" + TRAVA + ")");
        }
        int alargadas = 0;
        for (var restricao : restricoes(conexao, coluna)) {
            var noBanco = valoresDaLista(restricao.definicao(), restricao.coluna());
            if (noBanco.isPresent() && !noBanco.get().containsAll(coluna.valores())) {
                alargar(conexao, restricao, noBanco.get(), coluna.valores());
                alargadas++;
            }
        }
        conexao.commit();
        return alargadas;
    }

    private List<Restricao> restricoes(Connection conexao, ColunaDeLista coluna) throws SQLException {
        try (var consulta = conexao.prepareStatement(RESTRICOES_DA_COLUNA)) {
            consulta.setString(1, coluna.tabela());
            consulta.setString(2, coluna.coluna());
            var restricoes = new ArrayList<Restricao>();
            try (var linhas = consulta.executeQuery()) {
                while (linhas.next()) {
                    restricoes.add(new Restricao(linhas.getString(1), linhas.getString(2),
                            linhas.getString(3), linhas.getString(4)));
                }
            }
            return restricoes;
        }
    }

    private void alargar(Connection conexao, Restricao restricao, List<String> noBanco, List<String> noCodigo)
            throws SQLException {
        var valores = new LinkedHashSet<>(noBanco);
        valores.addAll(noCodigo);
        var lista = valores.stream().map(v -> "'" + v.replace("'", "''") + "'").collect(Collectors.joining(", "));
        try (var comando = conexao.createStatement()) {
            comando.execute("ALTER TABLE %s DROP CONSTRAINT %s, ADD CONSTRAINT %s CHECK (%s IN (%s))%s".formatted(
                    restricao.tabela(), restricao.nome(), restricao.nome(), restricao.coluna(), lista,
                    restricao.definicao().endsWith(NAO_VALIDADA) ? NAO_VALIDADA : ""));
        }
        log.info("Lista de {}.{} alargada: {} -> {}", restricao.tabela(), restricao.coluna(), noBanco, valores);
    }

    /** Colunas de enum gravado como texto, tiradas do Hibernate: enum novo entra sozinho. */
    Set<ColunaDeLista> colunas() {
        var colunas = new LinkedHashSet<ColunaDeLista>();
        SelectableConsumer coletar = (indice, coluna) -> {
            var tipo = coluna.getJdbcMapping();
            var classe = tipo.getMappedJavaType().getJavaTypeClass();
            if (classe.isEnum() && !coluna.isFormula() && tipo.getValueConverter() == null
                    && !tipo.getJdbcType().isNumber()) {
                colunas.add(new ColunaDeLista(coluna.getContainingTableExpression(), coluna.getSelectionExpression(),
                        Arrays.stream(classe.getEnumConstants()).map(v -> ((Enum<?>) v).name()).toList()));
            }
        };
        var metamodelo = entityManagerFactory.unwrap(SessionFactoryImplementor.class).getMappingMetamodel();
        metamodelo.forEachEntityDescriptor(entidade -> {
            entidade.getIdentifierMapping().forEachSelectable(coletar);
            entidade.getAttributeMappings().forEach(atributo -> atributo.forEachSelectable(coletar));
        });
        metamodelo.forEachCollectionDescriptor(colecao -> {
            var atributo = colecao.getAttributeMapping();
            atributo.getElementDescriptor().forEachSelectable(coletar);
            if (atributo.getIndexDescriptor() != null) {
                atributo.getIndexDescriptor().forEachSelectable(coletar);
            }
        });
        return colunas;
    }

    /** Valores da restrição, ou vazio quando ela não é só uma lista daquela coluna. */
    static Optional<List<String>> valoresDaLista(String definicao, String coluna) {
        var valores = TEXTO.matcher(definicao).results().map(r -> r.group(1).replace("''", "'")).toList();
        var forma = TEXTO.matcher(definicao).replaceAll("?");
        forma = CONVERSAO.matcher(forma.replace(NAO_VALIDADA, "")).replaceAll("").replaceAll("[()\\s]", "");
        var inicio = "CHECK" + coluna + "=";
        var lista = forma.equals(inicio + "?") || forma.matches(Pattern.quote(inicio) + "ANYARRAY\\[\\?(,\\?)*]");
        return lista ? Optional.of(valores) : Optional.empty();
    }
}
