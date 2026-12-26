package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = {"server.forward-headers-strategy=framework", "app.proxy.confiaveis=",
        "spring.application.name=aviso-de-lista-vazia"})
@ActiveProfiles("test")
@DisplayName("Repasse ligado sem lista: aviso na subida")
class AvisoDeListaVaziaIntegrationTest {

    @Test
    @DisplayName("Um aviso só, na subida")
    void avisaUmaVez(CapturedOutput saida) {
        assertThat(saida.getAll()).containsOnlyOnce("app.proxy.confiaveis não foi configurada");
    }
}
