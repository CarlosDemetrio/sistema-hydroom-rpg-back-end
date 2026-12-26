package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-113: Badalares como receita de habilidade")
class BadalarIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/badalares";
    private static final String HABILIDADES = "/api/jogos/{j}/config/habilidades";

    private List<String> nomes(Long jogoId) throws Exception {
        return ler(como(mestre, get(API).param("jogoId", jogoId.toString())), "$[*].nome");
    }

    private boolean ligados(Long jogoId) throws Exception {
        return ler(como(mestre, get("/api/v1/jogos/{j}/regras", jogoId)), "$.partes.BADALARES");
    }

    private Long primeiro(Long jogoId) throws Exception {
        return ((Number) ler(como(mestre, get(API).param("jogoId", jogoId.toString())), "$[0].id")).longValue();
    }

    private String exportar(Long jogoId) throws Exception {
        return como(mestre, get("/api/v1/jogos/{j}/config/export", jogoId)).andReturn().getResponse()
                .getContentAsString();
    }

    private void importar(Long jogoId, String arquivo) throws Exception {
        como(mestre, post("/api/v1/jogos/{j}/config/import", jogoId).content(arquivo))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    @DisplayName("jogo novo traz os 11, com a parte desligada; o Mestre liga e desliga")
    void jogoNovo() throws Exception {
        assertThat(nomes(jogo.getId())).hasSize(11).startsWith("Ryūkanki");
        assertThat(ligados(jogo.getId())).isFalse();
        for (boolean ligar : new boolean[]{true, false}) {
            como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                    .content("{\"partes\":{\"BADALARES\":" + ligar + "}}")).andExpect(status().isOk());
            assertThat(ligados(jogo.getId())).isEqualTo(ligar);
        }
    }

    @Test
    @DisplayName("o Mestre cadastra, edita e exclui; trazer repõe só o que falta")
    void cadastroETrazer() throws Exception {
        Long id = primeiro(jogo.getId());
        como(mestre, put(API + "/{id}", id).content("{\"custoTurno\":0,\"treino\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.custoTurno").isEmpty())
                .andExpect(jsonPath("$.treino").isEmpty())
                .andExpect(jsonPath("$.nome").value("Ryūkanki"));
        como(mestre, post(API).content("{\"jogoId\":%d,\"nome\":\"Meu\",\"tipo\":\"AVANCADO\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.ordemExibicao").value(12));
        como(mestre, delete(API + "/{id}", id)).andExpect(status().isNoContent());

        como(mestre, post("/api/v1/jogos/{j}/configuracoes/badalares/padrao", jogo.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        assertThat(nomes(jogo.getId())).hasSize(12).contains("Meu", "Ryūkanki");
    }

    @Test
    @DisplayName("quem não é o Mestre do jogo não escreve: 403")
    void soOMestre() throws Exception {
        Long id = primeiro(jogo.getId());
        var estranho = criarUsuario("Outro Mestre", "MESTRE");
        criarJogo(estranho, "Outro " + UUID.randomUUID());
        como(estranho, post(API).content("{\"jogoId\":%d,\"nome\":\"X\",\"tipo\":\"AVANCADO\"}".formatted(jogo.getId())))
                .andExpect(status().isForbidden());
        como(estranho, put(API + "/{id}", id).content("{\"nome\":\"X\"}")).andExpect(status().isForbidden());
        como(estranho, delete(API + "/{id}", id)).andExpect(status().isForbidden());
        como(estranho, post("/api/v1/jogos/{j}/configuracoes/badalares/padrao", jogo.getId()))
                .andExpect(status().isForbidden());
        como(estranho, get(API).param("jogoId", jogo.getId().toString())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("jogador não recebe o cadastro: 403 no GET e lista vazia no pacote; a habilidade mostra os nomes")
    void jogadorNaoRecebeOCadastro() throws Exception {
        Long id = primeiro(jogo.getId());
        var jogador = criarUsuario("Jogador", "JOGADOR");
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        como(mestre, post(HABILIDADES, jogo.getId())
                .content("{\"nome\":\"Golpe\",\"ordemExibicao\":1,\"badalares\":[\"Ryūkanki\"]}"))
                .andExpect(status().isCreated());

        como(jogador, get(API).param("jogoId", jogo.getId().toString())).andExpect(status().isForbidden());
        como(jogador, get(API + "/{id}", id)).andExpect(status().isForbidden());
        String pacote = "/api/v1/jogos/{j}/pacote-regras";
        como(jogador, get(pacote, jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.badalares").isEmpty());
        como(mestre, get(pacote, jogo.getId())).andExpect(jsonPath("$.badalares.length()").value(11));
        como(jogador, get(HABILIDADES, jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nome == 'Golpe')].badalares[0]").value("Ryūkanki"));
    }

    @Test
    @DisplayName("arquivo com custo de Badalar fora de 0 a 999 é recusado")
    void importarComCustoForaDaFaixa() throws Exception {
        for (String custo : List.of("\"custoAtivacao\":1000", "\"custoTurno\":-1")) {
            String arquivo = exportar(jogo.getId()).replace("\"badalares\":[{",
                    "\"badalares\":[{\"nome\":\"Caro\",\"tipo\":\"AVANCADO\"," + custo + "},{");
            como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId()).content(arquivo))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("a habilidade guarda quais usou; apagar o Badalar não a muda")
    void habilidadeGuarda() throws Exception {
        como(mestre, post(HABILIDADES, jogo.getId()).content(
                "{\"nome\":\"Golpe\",\"ordemExibicao\":1,\"custoEssencia\":8,\"badalares\":[\"Ryūkanki\",\"Ryūkanki\",\"Ryūenken\"]}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.badalares.length()").value(2));
        como(mestre, delete(API + "/{id}", primeiro(jogo.getId()))).andExpect(status().isNoContent());

        String lista = "$[?(@.nome == 'Golpe')].badalares[*]";
        List<String> usados = ler(como(mestre, get(HABILIDADES, jogo.getId())), lista);
        assertThat(usados).containsExactly("Ryūkanki", "Ryūenken");
    }

    @Test
    @DisplayName("exportar, trazer e duplicar levam o cadastro; arquivo sem a chave não liga a parte")
    void exportarImportarDuplicar() throws Exception {
        como(mestre, post(API).content("{\"jogoId\":%d,\"nome\":\"Meu\",\"tipo\":\"AVANCADO\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        Long destino = criarJogo(mestre, "Destino " + UUID.randomUUID()).getId();

        importar(destino, exportar(jogo.getId()));
        assertThat(nomes(destino)).hasSize(12).contains("Meu");
        assertThat(ligados(destino)).isFalse();

        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"BADALARES\":true}}"))
                .andExpect(status().isOk());
        importar(destino, exportar(jogo.getId()));
        assertThat(ligados(destino)).isTrue();

        Long copia = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().is2xxSuccessful()), "$.jogoId")).longValue();
        assertThat(nomes(copia)).hasSize(12).contains("Meu");
        assertThat(ligados(copia)).isTrue();
    }
}
