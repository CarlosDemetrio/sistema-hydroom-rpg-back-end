package br.com.hydroom.rpg.fichacontrolador.mensagens;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MensagemDeNaoEncontradoTest {

    @ParameterizedTest
    @DisplayName("Nome de classe vira nome de gente")
    @ValueSource(strings = {"AptidaoConfig", "AtributoConfig", "BonusConfig", "MembroCorpoConfig", "ClasseEquipamentoInicial", "ClassePersonagem", "ItemConfig", "NpcDificuldadeConfig", "Raca", "RacaEquipamentoInicial", "ClasseAptidaoBonus", "ClasseBonus", "ClassePontosConfig", "ClasseVantagemPreDefinida", "ItemEfeito", "ItemRequisito", "JogoParticipante", "Participacao", "RacaBonusAtributo", "RacaClassePermitida", "RacaPontosConfig", "RacaVantagemPreDefinida", "RaridadeItemConfig", "TipoItemConfig", "HabilidadeConfig", "VantagemConfig", "VantagemEfeito", "VantagemPreRequisito"})
    void traduzNomeInterno(String interno) {
        assertThat(new ResourceNotFoundException(interno, 3L).getMessage())
                .doesNotStartWith(interno + " ")
                .endsWith(" com ID 3 não encontrado");
    }

    @Test
    @DisplayName("Nome que já é de gente fica igual (a carteira compara o começo)")
    void mantemNomeDeGente() {
        assertThat(new ResourceNotFoundException("Moeda", 3L).getMessage()).isEqualTo("Moeda com ID 3 não encontrado");
    }
}
