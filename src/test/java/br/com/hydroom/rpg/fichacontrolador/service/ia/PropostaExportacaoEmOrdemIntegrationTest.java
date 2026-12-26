package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Desfazer compara a exportação de antes e de depois: ela não pode depender da ordem física das linhas.
 * No PostgreSQL, gravar uma linha a move; no H2 este teste passa mesmo sem a ordenação.
 */
class PropostaExportacaoEmOrdemIntegrationTest extends PropostaTestBase {

    @Test
    @DisplayName("A exportação não muda quando as linhas das sublistas só são regravadas")
    void mesmaOrdemDepoisDeRegravar() {
        ConfigExportResponse antes = exportar();

        Map.of("classe_bonus", "classe_id", "classe_aptidao_bonus", "classe_id",
                        "raca_bonus_atributos", "raca_id", "raca_classes_permitidas", "raca_id",
                        "vantagem_efeito", "vantagem_config_id", "vantagem_pre_requisitos", "vantagem_id")
                .forEach((tabela, dono) -> jdbc.update("update " + tabela + " set updated_at = updated_at where id in "
                        + "(select min(id) from " + tabela + " group by " + dono + ")"));

        assertThat(exportar()).isEqualTo(antes);
    }
}
