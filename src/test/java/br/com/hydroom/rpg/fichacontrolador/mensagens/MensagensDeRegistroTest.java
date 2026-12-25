package br.com.hydroom.rpg.fichacontrolador.mensagens;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MensagensDeRegistroTest {

    @ParameterizedTest(name = "{0}: {1}")
    @DisplayName("Registro ausente ou de outro dono não mostra nome de classe")
    @CsvSource(delimiter = ',', quoteCharacter = '`', value = {
            "service/FichaItemService.java, ItemConfig não encontrado",
            "service/ProspeccaoService.java, DadoProspeccaoConfig não encontrado",
            "service/FichaVantagemService.java, FichaVantagem não encontrada",
            "service/FichaPreviewService.java, FichaVida não",
            "service/FichaPreviewService.java, FichaEssencia não",
            "service/FichaPreviewService.java, FichaAmeaca não",
            "service/configuracao/ClassePontosConfigService.java, ClassePontosConfig não pertence",
            "service/configuracao/RacaPontosConfigService.java, RacaPontosConfig não pertence",
            "service/configuracao/ClasseVantagemPreDefinidaService.java, ClasseVantagemPreDefinida não pertence",
            "service/configuracao/RacaVantagemPreDefinidaService.java, RacaVantagemPreDefinida não pertence"
    })
    void naoMostraNomeInterno(String arquivo, String trechoAntigo) throws IOException {
        assertThat(Files.readString(Path.of("src/main/java/br/com/hydroom/rpg/fichacontrolador/", arquivo))).doesNotContain(trechoAntigo.replace('~', ','));
    }
}
