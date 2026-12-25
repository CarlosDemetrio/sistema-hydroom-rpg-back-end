package br.com.hydroom.rpg.fichacontrolador.mensagens;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MensagensDeSituacaoTest {

    @ParameterizedTest(name = "{0}: {1}")
    @DisplayName("Situação aparece sem nome de enum nem de campo")
    @CsvSource(delimiter = ',', quoteCharacter = '`', value = {
            "service/FichaService.java, em RASCUNHO.",
            "service/FichaService.java, Fichas com status",
            "service/FichaService.java, Use ATIVA~ MORTA ou ABANDONADA",
            "service/FichaService.java, visivelGlobalmente é aplicável",
            "service/FichaService.java, ConfigId: ",
            "service/JogoParticipanteService.java, participante com status",
            "service/ProspeccaoService.java, um uso com status",
            "service/ProspeccaoService.java, Apenas usos PENDENTES",
            "service/FichaVisibilidadeService.java, para fichaId=",
            "service/FichaVantagemService.java, Use o endpoint"
    })
    void naoMostraNomeInterno(String arquivo, String trechoAntigo) throws IOException {
        assertThat(Files.readString(Path.of("src/main/java/br/com/hydroom/rpg/fichacontrolador/", arquivo))).doesNotContain(trechoAntigo.replace('~', ','));
    }
}
