package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** O log identifica a pessoa pelo id da conta. Mensagem de exceção também vai para o log. */
@DisplayName("Nenhum e-mail no log")
class LogSemEmailTest {

    private static final Pattern NO_LOG = Pattern.compile(
            "log\\.\\w+\\([^;]*(\\bemail\\w*\\b\\s*[,)]|getEmail\\(\\)|\"email\"|\\bsearch\\s*[,)])");
    private static final Pattern NA_EXCECAO = Pattern.compile(
            "new \\w+Exception\\([^;]*(\\+\\s*email|,\\s*email\\w*\\)|getEmail\\(\\))");
    /** O nome da autenticação é o e-mail. */
    private static final Pattern NOME_DA_AUTENTICACAO = Pattern.compile(
            "(log\\.\\w+|new \\w+Exception)\\([^;]*\\b(auth\\w*|principal)(\\(\\))?\\.getName\\(\\)");

    @Test
    @DisplayName("Nem nas linhas de log, nem nas mensagens de exceção")
    void codigoNaoRegistraEmail() throws IOException {
        List<String> achados = new ArrayList<>();
        List<Path> arquivos;
        try (var caminhos = Files.walk(Path.of("src/main/java"))) {
            arquivos = caminhos.filter(c -> c.toString().endsWith(".java")).toList();
        }
        for (Path arquivo : arquivos) {
            String fonte = Files.readString(arquivo);
            for (Pattern padrao : List.of(NO_LOG, NA_EXCECAO, NOME_DA_AUTENTICACAO)) {
                padrao.matcher(fonte).results()
                        .forEach(r -> achados.add(arquivo.getFileName() + ": " + r.group()));
            }
        }

        assertThat(arquivos).hasSizeGreaterThan(100);
        assertThat(achados).isEmpty();
    }
}
