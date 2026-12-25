package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.FichaCalculationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.*;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Compara o banco inteiro, e não só a exportação: pega também o que ela não mostra. */
@DisplayName("Proposta da IA não muda nada além do que promete")
class PropostaNaoMudaOutraCoisaIntegrationTest extends PropostaTestBase {

    @MockitoSpyBean private FichaCalculationService calculo;

    @Test
    @DisplayName("A prévia deixa todas as tabelas como estavam")
    void previaNaoMudaNenhumaTabela() {
        ficha("Um");
        ficha("Dois");
        var antes = banco();
        String genero = exportar().generos().getFirst().nome();

        propor(op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL"),
                op(CRIAR, VANTAGEM, "Segredo", "nivelMaximo", 1, "formulaCusto", "1", "tipoVantagem", "INSOLITUS",
                        "efeitos", List.of(Map.of("tipoEfeito", "BONUS_VIDA", "valorFixo", 5))),
                op(EXCLUIR, GENERO, genero));

        assertThat(antes).hasSizeGreaterThan(40);
        assertThat(banco()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Falha no meio do recálculo: nenhuma tabela muda e dá para tentar de novo")
    void falhaNoRecalculoNaoGravaNada() {
        ficha("Um");
        ficha("Dois");
        Long id = propor(op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL"), op(CRIAR, GENERO, "Agênero")).getId();
        var antes = banco();
        AtomicInteger vezes = new AtomicInteger();
        Mockito.doAnswer(chamada -> {
            if (vezes.incrementAndGet() == 2) {
                throw new IllegalStateException("queda");
            }
            return chamada.callRealMethod();
        }).when(calculo).recalcularBonus(Mockito.any(), Mockito.any(), Mockito.any());

        assertThatThrownBy(() -> service.aplicar(id, true)).hasMessageContaining("queda");

        assertThat(banco()).isEqualTo(antes);
        assertThat(service.buscar(id).getStatus()).isEqualTo(StatusPropostaIa.PENDENTE);
    }

    @Test
    @DisplayName("Desfazer é recusado, com o nome, quando apagaria o que o Mestre fez depois")
    void desfazerNaoApagaTrabalhoPosterior() {
        service.aplicar(propor(op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL")).getId(), true);
        Long atributo = jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND nome = 'Zelo'",
                Long.class, jogoId);
        var dificuldade = jdbc.queryForMap(
                "SELECT id, nome FROM npc_dificuldade_config WHERE jogo_id = ? ORDER BY id LIMIT 1", jogoId);
        jdbc.update("INSERT INTO npc_dificuldade_atributo (npc_dificuldade_config_id, atributo_config_id, valor_base, "
                + "created_at, updated_at) VALUES (?, ?, 7, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                dificuldade.get("id"), atributo);
        var antes = banco();

        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).isInstanceOf(ConflictException.class)
                .hasMessageContaining("o que ela não mudou: " + dificuldade.get("nome") + ".");

        assertThat(banco()).isEqualTo(antes);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM propostas_ia WHERE desfaz_de IS NOT NULL", Long.class)).isZero();
    }

    /** Todas as tabelas, menos a das propostas. */
    private Map<String, List<String>> banco() {
        Map<String, List<String>> tabelas = new TreeMap<>();
        jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE lower(table_schema) = 'public'",
                String.class).stream().filter(t -> !t.equalsIgnoreCase("propostas_ia")).forEach(t ->
                tabelas.put(t, jdbc.queryForList("SELECT * FROM \"" + t + "\"").stream()
                        .map(PropostaNaoMudaOutraCoisaIntegrationTest::linha).sorted().toList()));
        return tabelas;
    }

    private static String linha(Map<String, Object> colunas) {
        Map<String, Object> legivel = new TreeMap<>(colunas);
        legivel.replaceAll((coluna, valor) -> valor instanceof byte[] bytes ? Arrays.toString(bytes) : valor);
        return legivel.toString();
    }
}
