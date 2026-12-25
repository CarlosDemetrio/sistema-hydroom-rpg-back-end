package br.com.hydroom.rpg.fichacontrolador.mensagens;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MensagensDeEfeitoTest {

    @ParameterizedTest(name = "{0}: {1}")
    @DisplayName("Efeito e requisito falam como gente")
    @CsvSource(delimiter = ',', quoteCharacter = '`', value = {
            "service/configuracao/VantagemEfeitoService.java, atributoAlvoId é obrigatório",
            "service/configuracao/VantagemEfeitoService.java, aptidaoAlvoId é obrigatório",
            "service/configuracao/VantagemEfeitoService.java, bonusAlvoId é obrigatório",
            "service/configuracao/VantagemEfeitoService.java, membroAlvoId é obrigatório",
            "service/configuracao/VantagemEfeitoService.java, formula é obrigatória para FORMULA_CUSTOMIZADA",
            "service/configuracao/VantagemEfeitoService.java, valorFixo ou valorPorNivel",
            "service/configuracao/ItemEfeitoService.java, atributoAlvoId é obrigatório",
            "service/configuracao/ItemEfeitoService.java, aptidaoAlvoId é obrigatório",
            "service/configuracao/ItemEfeitoService.java, bonusAlvoId é obrigatório",
            "service/configuracao/ItemEfeitoService.java, valorFixo é obrigatório",
            "service/configuracao/ItemRequisitoService.java, alvo é obrigatório para requisito do tipo"
    })
    void naoMostraNomeInterno(String arquivo, String trechoAntigo) throws IOException {
        assertThat(Files.readString(Path.of("src/main/java/br/com/hydroom/rpg/fichacontrolador/", arquivo))).doesNotContain(trechoAntigo.replace('~', ','));
    }
}
