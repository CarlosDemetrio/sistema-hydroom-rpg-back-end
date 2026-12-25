package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.controller.ContratoMvcTestBase;
import br.com.hydroom.rpg.fichacontrolador.model.RaridadeItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.TipoItemConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Tags em itens e habilidades")
class TagsDeCadastroIntegrationTest extends ContratoMvcTestBase {

    private static final String NOME = "Cadastro com tags";

    @ParameterizedTest
    @ValueSource(strings = {"itens", "habilidades"})
    @DisplayName("Criar e ler; PUT sem tags mantém; [] limpa; recriar traz só as novas")
    void cicloDeVida(String cadastro) throws Exception {
        Long id = criar(cadastro, "[\" Porto  Alto \",\"porto alto\",\"raro\"]");
        assertThat(tags(cadastro, jogo.getId(), id)).containsExactly("Porto Alto", "raro");

        atualizar(cadastro, id, "{\"descricao\":\"nova\"}");
        assertThat(tags(cadastro, jogo.getId(), id)).containsExactly("Porto Alto", "raro");
        atualizar(cadastro, id, "{\"tags\":null}");
        assertThat(tags(cadastro, jogo.getId(), id)).containsExactly("Porto Alto", "raro");
        atualizar(cadastro, id, "{\"tags\":[\"só esta\"]}");
        assertThat(tags(cadastro, jogo.getId(), id)).containsExactly("só esta");
        atualizar(cadastro, id, "{\"tags\":[]}");
        assertThat(tags(cadastro, jogo.getId(), id)).isEmpty();

        atualizar(cadastro, id, "{\"tags\":[\"velha\"]}");
        excluir(cadastro, id);
        Long recriado = criar(cadastro, "[\"nova\"]");
        assertThat(recriado).isEqualTo(id);
        assertThat(tags(cadastro, jogo.getId(), recriado)).containsExactly("nova");
        excluir(cadastro, recriado);
        assertThat(tags(cadastro, jogo.getId(), criar(cadastro, "null"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"itens", "habilidades"})
    @DisplayName("Duplicar o jogo leva as tags, e mudar na cópia não muda no original")
    void duplicarJogo(String cadastro) throws Exception {
        Long id = criar(cadastro, "[\"original\"]");
        Number copia = JsonPath.read(corpo(como(mestre, post("/api/v1/jogos/{id}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia das tags\"}")).andExpect(status().isCreated())), "$.jogoId");
        Long naCopia = idNoJogo(cadastro, copia.longValue());
        assertThat(tags(cadastro, copia.longValue(), naCopia)).containsExactly("original");

        atualizar(cadastro, copia.longValue(), naCopia, "{\"tags\":[\"mudada\"]}");
        assertThat(tags(cadastro, jogo.getId(), id)).containsExactly("original");
    }

    @ParameterizedTest
    @ValueSource(strings = {"itens", "habilidades"})
    @DisplayName("Exportar e importar leva; arquivo sem tags importa e mantém as do excluído")
    void exportarImportar(String cadastro) throws Exception {
        criar(cadastro, "[\"viaja\"]");
        String arquivo = corpo(como(mestre, get("/api/v1/jogos/{id}/config/export", jogo.getId()))
                .andExpect(status().isOk()));

        Long destino = criarJogo(mestre, "Destino das tags").getId();
        importar(destino, arquivo);
        Long importado = idNoJogo(cadastro, destino);
        assertThat(tags(cadastro, destino, importado)).containsExactly("viaja");

        String antigo = arquivo.replaceAll(",\"tags\":\\[[^\\]]*\\]", "");
        assertThat(antigo).doesNotContain("\"tags\"");
        Long outro = criarJogo(mestre, "Destino antigo").getId();
        importar(outro, antigo);
        assertThat(tags(cadastro, outro, idNoJogo(cadastro, outro))).isEmpty();

        excluir(cadastro, destino, importado);
        importar(destino, antigo);
        assertThat(tags(cadastro, destino, idNoJogo(cadastro, destino))).containsExactly("viaja");
    }

    // ==================== apoio ====================

    private static String base(String cadastro, Long jogoId) {
        return cadastro.equals("itens") ? "/api/v1/configuracoes/itens"
                : "/api/jogos/" + jogoId + "/config/habilidades";
    }

    private Long criar(String cadastro, String tags) throws Exception {
        String campos = "\"nome\":\"" + NOME + "\",\"ordemExibicao\":900,\"tags\":" + tags;
        if (cadastro.equals("itens")) {
            campos += ",\"jogoId\":%d,\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1"
                    .formatted(jogo.getId(), primeiro(RaridadeItemConfig.class), primeiro(TipoItemConfig.class));
        }
        Number id = JsonPath.read(corpo(como(mestre, post(base(cadastro, jogo.getId())).content("{" + campos + "}"))
                .andExpect(status().isCreated())), "$.id");
        return id.longValue();
    }

    private void atualizar(String cadastro, Long id, String json) throws Exception {
        atualizar(cadastro, jogo.getId(), id, json);
    }

    private void atualizar(String cadastro, Long jogoId, Long id, String json) throws Exception {
        como(mestre, put(base(cadastro, jogoId) + "/{id}", id).content(json)).andExpect(status().isOk());
    }

    private void excluir(String cadastro, Long id) throws Exception {
        excluir(cadastro, jogo.getId(), id);
    }

    private void excluir(String cadastro, Long jogoId, Long id) throws Exception {
        como(mestre, delete(base(cadastro, jogoId) + "/{id}", id)).andExpect(status().isNoContent());
    }

    private void importar(Long jogoId, String arquivo) throws Exception {
        como(mestre, post("/api/v1/jogos/{id}/config/import", jogoId).content(arquivo))
                .andExpect(status().isNoContent());
    }

    private List<String> tags(String cadastro, Long jogoId, Long id) throws Exception {
        return JsonPath.read(corpo(como(mestre, get(base(cadastro, jogoId) + "/{id}", id))
                .andExpect(status().isOk())), "$.tags");
    }

    private Long idNoJogo(String cadastro, Long jogoId) {
        String entidade = cadastro.equals("itens") ? "ItemConfig" : "HabilidadeConfig";
        return entityManager.createQuery(
                        "select c.id from " + entidade + " c where c.jogo.id = :jogo and c.nome = :nome", Long.class)
                .setParameter("jogo", jogoId).setParameter("nome", NOME).getSingleResult();
    }

    private Long primeiro(Class<?> tipo) {
        return entityManager.createQuery(
                        "select c.id from " + tipo.getSimpleName() + " c where c.jogo.id = :jogo order by c.id", Long.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
    }

    private static String corpo(org.springframework.test.web.servlet.ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
