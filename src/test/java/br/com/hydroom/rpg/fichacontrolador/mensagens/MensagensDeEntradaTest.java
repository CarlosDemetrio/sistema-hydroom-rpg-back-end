package br.com.hydroom.rpg.fichacontrolador.mensagens;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MensagensDeEntradaTest {

    @ParameterizedTest(name = "{0}.{1}")
    @DisplayName("Campo recusado é explicado sem o nome interno")
    @CsvSource({
            "AtualizarAtributoRequest, atributoConfigId, nulo, Escolha o atributo",
            "AtualizarAtributoRequest, base, -1, O valor base não pode ser negativo",
            "AtualizarAtributoRequest, nivel, -1, O nível não pode ser negativo",
            "AtualizarAptidaoRequest, aptidaoConfigId, nulo, Escolha a aptidão",
            "AtualizarAptidaoRequest, base, -1, O valor base não pode ser negativo",
            "AtualizarStatusFichaRequest, status, nulo, Escolha a situação da ficha",
            "AtualizarVisibilidadeGlobalRequest, visivelGlobalmente, nulo, Informe se o NPC fica visível para todos",
            "AlterarStatusUsuarioRequest, novaRole, x, O papel deve ser Mestre ou Jogador",
            "AlterarTipoUsuarioRequest, novaRole, x, O papel deve ser Mestre ou Jogador",
            "AtualizarProspeccaoRequest, dadoProspeccaoConfigId, nulo, Escolha o dado de prospecção",
            "AtualizarVidaRequest$MembroVidaRequest, membroCorpoConfigId, nulo, Escolha o membro do corpo",
            "configuracao.RacaClassePermitidaRequest, classeId, nulo, Escolha a classe",
            "configuracao.ClasseBonusRequest, bonusId, nulo, Escolha o bônus",
            "configuracao.ClasseAptidaoBonusRequest, aptidaoId, nulo, Escolha a aptidão",
            "configuracao.CreateNpcDificuldadeConfigRequest, jogoId, nulo, Jogo é obrigatório",
            "configuracao.NpcDificuldadeAtributoRequest, atributoId, nulo, Escolha o atributo",
            "configuracao.RacaBonusAtributoRequest, atributoId, nulo, Escolha o atributo"
    })
    void explicaSemNomeInterno(String dto, String campo, String valor, String mensagem) throws Exception {
        Class<?> tipo = Class.forName("br.com.hydroom.rpg.fichacontrolador.dto.request." + dto);
        Object entrada = switch (valor) {
            case "nulo" -> null;
            case "-1" -> -1;
            default -> valor;
        };
        try (var fabrica = Validation.buildDefaultValidatorFactory()) {
            assertThat(fabrica.getValidator().validateValue(tipo, campo, entrada))
                    .extracting(v -> v.getMessage())
                    .containsExactly(mensagem);
        }
    }
}
