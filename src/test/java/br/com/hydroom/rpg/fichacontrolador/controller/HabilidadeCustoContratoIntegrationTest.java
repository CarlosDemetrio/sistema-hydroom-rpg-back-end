package br.com.hydroom.rpg.fichacontrolador.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-22A: custo de essência no cadastro de habilidades")
class HabilidadeCustoContratoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/jogos/{j}/config/habilidades";

    private Long criar(String nome, String custo) throws Exception {
        return ((Number) ler(como(mestre, post(API, jogo.getId())
                .content("{\"nome\":\"%s\",\"ordemExibicao\":1,\"custoEssencia\":%s}".formatted(nome, custo)))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    private List<Integer> custos(Long jogoId, String nome) throws Exception {
        return ler(como(mestre, get(API, jogoId)), "$[?(@.nome == '%s')].custoEssencia".formatted(nome));
    }

    @Test
    @DisplayName("grava o custo; zero e nulo ficam sem custo, também ao atualizar")
    void gravaEApaga() throws Exception {
        Long id = criar("Giro", "3");
        criar("Passo", "0");

        assertThat(custos(jogo.getId(), "Giro")).containsExactly(3);
        assertThat(custos(jogo.getId(), "Passo")).containsExactly((Integer) null);

        como(mestre, put(API + "/{id}", jogo.getId(), id).content("{\"custoEssencia\":5}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.custoEssencia").value(5));
        como(mestre, put(API + "/{id}", jogo.getId(), id).content("{\"custoEssencia\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.custoEssencia").isEmpty());
        como(mestre, put(API + "/{id}", jogo.getId(), id).content("{\"custoEssencia\":2}"))
                .andExpect(status().isOk());
        como(mestre, put(API + "/{id}", jogo.getId(), id).content("{\"custoEssencia\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.custoEssencia").isEmpty())
                .andExpect(jsonPath("$.nome").value("Giro"));
    }

    @Test
    @DisplayName("custo fora de 0 a 999 é 400")
    void foraDaFaixa() throws Exception {
        Long id = criar("Giro", "999");
        for (String custo : List.of("-1", "1000")) {
            como(mestre, post(API, jogo.getId())
                    .content("{\"nome\":\"X\",\"ordemExibicao\":1,\"custoEssencia\":" + custo + "}"))
                    .andExpect(status().isBadRequest());
            como(mestre, put(API + "/{id}", jogo.getId(), id).content("{\"custoEssencia\":" + custo + "}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("exportar, importar e duplicar o jogo levam o custo; arquivo antigo importa")
    void exportarImportarEDuplicar() throws Exception {
        criar("Giro", "3");
        String exportado = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andReturn().getResponse().getContentAsString();
        Long destino = criarJogo(mestre, "Destino " + UUID.randomUUID()).getId();

        como(mestre, post("/api/v1/jogos/{j}/config/import", destino).content(exportado))
                .andExpect(status().is2xxSuccessful());
        assertThat(custos(destino, "Giro")).containsExactly(3);

        como(mestre, post("/api/v1/jogos/{j}/config/import", destino)
                .content(exportado.replace("\"nome\":\"Giro\"", "\"nome\":\"Antiga\"")
                        .replace(",\"custoEssencia\":3", "")))
                .andExpect(status().is2xxSuccessful());
        assertThat(custos(destino, "Antiga")).containsExactly((Integer) null);

        Long copia = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().is2xxSuccessful()), "$.jogoId")).longValue();
        assertThat(custos(copia, "Giro")).containsExactly(3);
    }
}
