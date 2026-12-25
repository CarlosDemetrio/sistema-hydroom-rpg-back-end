package br.com.hydroom.rpg.fichacontrolador.mensagens;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MensagensDePreRequisitoTest {

    @ParameterizedTest(name = "{0}: {1}")
    @DisplayName("Pré-requisito de vantagem fala como gente")
    @CsvSource(delimiter = ',', quoteCharacter = '`', value = {
            "service/configuracao/VantagemConfiguracaoService.java, requisitoId é obrigatório",
            "service/configuracao/VantagemConfiguracaoService.java, racaId é obrigatório",
            "service/configuracao/VantagemConfiguracaoService.java, classeId é obrigatório",
            "service/configuracao/VantagemConfiguracaoService.java, atributoId é obrigatório",
            "service/configuracao/VantagemConfiguracaoService.java, valorMinimo é obrigatório",
            "service/configuracao/VantagemConfiguracaoService.java, aptidaoId é obrigatório"
    })
    void naoMostraNomeInterno(String arquivo, String trechoAntigo) throws IOException {
        assertThat(Files.readString(Path.of("src/main/java/br/com/hydroom/rpg/fichacontrolador/", arquivo))).doesNotContain(trechoAntigo.replace('~', ','));
    }
}
