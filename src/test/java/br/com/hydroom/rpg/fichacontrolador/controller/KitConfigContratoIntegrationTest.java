package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Kits de aventureiro pela API")
class KitConfigContratoIntegrationTest extends ContratoMvcTestBase {

    private static final String KITS = "/api/v1/configuracoes/kits";

    @BeforeEach
    void entrar() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
    }

    @Test
    @DisplayName("Jogo novo tem 13 kits; o do Viajante pesa 8 kg e custa 154 pratas, em Bronze")
    void kitsDoJogoNovo() throws Exception {
        String kits = listar(jogo.getId());

        assertThat((List<String>) JsonPath.read(kits, "$[*].nome")).hasSize(13)
                .startsWith("Kit de Aventureiro", "Kit do Viajante");
        assertThat((List<Double>) JsonPath.read(kits, "$[?(@.nome == 'Kit do Viajante')].pesoTotal"))
                .containsExactly(8.0);
        assertThat((List<Integer>) JsonPath.read(kits, "$[?(@.nome == 'Kit do Viajante')].valorTotal"))
                .containsExactly(15_400);
        assertThat((List<Double>) JsonPath.read(kits, "$[?(@.nome != 'Acampamento do Grupo')].pesoTotal"))
                .hasSize(12).allSatisfy(peso -> assertThat(peso).isLessThanOrEqualTo(8.0));
    }

    @Test
    @DisplayName("Preço acima do limite: 400 com frase clara, ao criar e ao editar; no limite entra")
    void precoAcimaDoLimite() throws Exception {
        Long item = idDoItem(jogo.getId(), "Tocha");
        String frase = "O preço passa do limite: o maior é 2.147.483.647 na moeda dos preços "
                + "(em Bronze, perto de 214 Joia).";

        como(mestre, put("/api/v1/configuracoes/itens/{id}", item).content("{\"valor\":2147483648}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.valor").value(frase));
        como(mestre, post("/api/v1/configuracoes/itens").content(("{\"jogoId\":%d,\"nome\":\"Coroa\","
                + "\"raridadeId\":1,\"tipoId\":1,\"peso\":1,\"valor\":3000000000,\"nivelMinimo\":1,"
                + "\"ordemExibicao\":999}").formatted(jogo.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.valor").value(frase));
        como(mestre, put("/api/v1/configuracoes/itens/{id}", item).content("{\"valor\":2147483647}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value(2147483647));
    }

    @Test
    @DisplayName("Criar, ler e editar pela API: texto vazio apaga e item repetido é recusado")
    void crud() throws Exception {
        Long item = idDoItem(jogo.getId(), "Tocha");
        Long id = criarEObterId(KITS, ("{\"jogoId\":%d,\"nome\":\"Luz\",\"descricao\":\"Para a noite\","
                + "\"icone\":\"lorc/torch\",\"pecas\":[{\"itemConfigId\":%d,\"quantidade\":3}]}")
                .formatted(jogo.getId(), item));
        como(mestre, get(KITS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ordemExibicao").value(14))
                .andExpect(jsonPath("$.pecas[0].nome").value("Tocha"))
                .andExpect(jsonPath("$.pecas[0].quantidade").value(3));

        como(mestre, put(KITS + "/{id}", id).content("{\"descricao\":\"\",\"icone\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Luz"))
                .andExpect(jsonPath("$.descricao").doesNotExist())
                .andExpect(jsonPath("$.icone").doesNotExist())
                .andExpect(jsonPath("$.pecas", hasSize(1)));

        String repetido = "{\"pecas\":[{\"itemConfigId\":%d,\"quantidade\":1},{\"itemConfigId\":%d,\"quantidade\":1}]}"
                .formatted(item, item);
        como(mestre, put(KITS + "/{id}", id).content(repetido)).andExpect(status().isBadRequest());
        for (String pecas : List.of("[]", "[{\"itemConfigId\":%d,\"quantidade\":0}]".formatted(item),
                "[{\"itemConfigId\":%d,\"quantidade\":100}]".formatted(item))) {
            como(mestre, put(KITS + "/{id}", id).content("{\"pecas\":" + pecas + "}"))
                    .andExpect(status().isBadRequest());
        }
        como(mestre, put(KITS + "/{id}", id).content("{\"icone\":\"https://exemplo.com/x.png\"}"))
                .andExpect(status().isBadRequest());
        como(mestre, delete(KITS + "/{id}", id)).andExpect(status().isNoContent());
        como(mestre, get(KITS + "/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Abrir pela API devolve as linhas; kit inexistente é 404 e pedido sem kit é 400")
    void abrirNaFicha() throws Exception {
        Long kit = ((Number) JsonPath.<List<Number>>read(listar(jogo.getId()),
                "$[?(@.nome == 'Kit de Aventureiro')].id").getFirst()).longValue();
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId()), jogo.getId());
        String rota = "/api/v1/fichas/{f}/itens/kit";

        como(mestre, post(rota, ficha).content("{\"kitId\":%d}".formatted(kit)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].nome").isNotEmpty());
        como(jogador, post(rota, ficha).content("{\"kitId\":%d}".formatted(kit)))
                .andExpect(status().isForbidden());
        como(mestre, post(rota, ficha).content("{\"kitId\":999999}")).andExpect(status().isNotFound());
        como(mestre, post(rota, ficha).content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Jogador lê e não escreve; quem é de outro jogo não faz nada")
    void permissoes() throws Exception {
        Long id = ((Number) JsonPath.<List<Number>>read(listar(jogo.getId()), "$[*].id").getFirst()).longValue();
        var estranho = criarUsuario("Estranho", "MESTRE");
        criarJogo(estranho, "Outro " + UUID.randomUUID());
        String novo = "{\"jogoId\":%d,\"nome\":\"X\",\"pecas\":[{\"itemConfigId\":1,\"quantidade\":1}]}"
                .formatted(jogo.getId());

        como(jogador, get(KITS).param("jogoId", jogo.getId().toString())).andExpect(status().isOk());
        como(jogador, get(KITS + "/{id}", id)).andExpect(status().isOk());
        como(jogador, post(KITS).content(novo)).andExpect(status().isForbidden());
        como(jogador, put(KITS + "/{id}", id).content("{}")).andExpect(status().isForbidden());
        como(jogador, delete(KITS + "/{id}", id)).andExpect(status().isForbidden());

        como(estranho, get(KITS).param("jogoId", jogo.getId().toString())).andExpect(status().isForbidden());
        como(estranho, get(KITS + "/{id}", id)).andExpect(status().isForbidden());
        como(estranho, post(KITS).content(novo)).andExpect(status().isForbidden());
        como(estranho, put(KITS + "/{id}", id).content("{}")).andExpect(status().isForbidden());
        como(estranho, delete(KITS + "/{id}", id)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Duplicar e exportar/importar levam o kit com itens do jogo novo")
    void copias() throws Exception {
        Long item = idDoItem(jogo.getId(), "Tocha");
        criarEObterId(KITS, "{\"jogoId\":%d,\"nome\":\"Luz\",\"pecas\":[{\"itemConfigId\":%d,\"quantidade\":3}]}"
                .formatted(jogo.getId(), item));

        Long copia = ((Number) JsonPath.read(como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                        .content("{\"novoNome\":\"Duplicado %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString(),
                "$.jogoId")).longValue();
        conferirKit(copia);

        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var destino = criarJogo(mestre, "Destino " + UUID.randomUUID());
        Long luz = idDoKit(destino.getId(), "Kit de Aventureiro");
        como(mestre, delete(KITS + "/{id}", luz)).andExpect(status().isNoContent());
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        conferirKit(destino.getId());
        assertThat((List<String>) JsonPath.read(listar(destino.getId()), "$[*].nome")).hasSize(14)
                .contains("Kit de Aventureiro");

        // Arquivo de antes dos kits continua importando
        ObjectNode antigo = (ObjectNode) JsonMapper.shared().readTree(arquivo);
        antigo.remove("kits");
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(antigo.toString()))
                .andExpect(status().is2xxSuccessful());
    }

    /** As peças do kit apontam para os itens do próprio jogo. */
    private void conferirKit(Long jogoId) throws Exception {
        assertThat((List<Integer>) JsonPath.read(listar(jogoId), "$[?(@.nome == 'Luz')].pecas[0].itemConfigId"))
                .containsExactly(idDoItem(jogoId, "Tocha").intValue());
    }

    private String listar(Long jogoId) throws Exception {
        return como(mestre, get(KITS).param("jogoId", jogoId.toString())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private Long idDoKit(Long jogoId, String nome) throws Exception {
        return ((Number) JsonPath.<List<Number>>read(listar(jogoId), "$[?(@.nome == '" + nome + "')].id")
                .getFirst()).longValue();
    }

    private Long idDoItem(Long jogoId, String nome) {
        return entityManager.createQuery(
                        "select i.id from ItemConfig i where i.jogo.id = :j and i.nome = :n", Long.class)
                .setParameter("j", jogoId).setParameter("n", nome).getSingleResult();
    }
}
