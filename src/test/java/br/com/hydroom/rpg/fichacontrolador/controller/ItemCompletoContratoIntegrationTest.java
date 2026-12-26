package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.transaction.TestTransaction;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Item criado de uma vez, com efeitos e requisitos")
class ItemCompletoContratoIntegrationTest extends ContratoMvcTestBase {

    private static final String ITENS = "/api/v1/configuracoes/itens";
    private static final String DOIS_EFEITOS = "[{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":2},"
            + "{\"tipoEfeito\":\"BONUS_ESSENCIA\",\"valorFixo\":3}]";
    private static final String DOIS_REQUISITOS = "[{\"tipo\":\"NIVEL\",\"valorMinimo\":2},"
            + "{\"tipo\":\"RACA\",\"alvo\":\"Humano\"}]";

    @BeforeEach
    void entrar() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
    }

    @Test
    @DisplayName("Criar com 2 efeitos e 2 requisitos grava tudo e devolve na resposta")
    void criaCompleto() throws Exception {
        Long id = criarEObterId(ITENS, corpo("Anel", ",\"efeitos\":" + DOIS_EFEITOS
                + ",\"requisitos\":" + DOIS_REQUISITOS));

        como(mestre, get(ITENS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.efeitos", hasSize(2)))
                .andExpect(jsonPath("$.requisitos", hasSize(2)));
        como(mestre, post(ITENS).content(corpo("Elmo", ",\"efeitos\":" + DOIS_EFEITOS
                + ",\"requisitos\":" + DOIS_REQUISITOS)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.efeitos", hasSize(2)))
                .andExpect(jsonPath("$.requisitos", hasSize(2)));
    }

    @Test
    @DisplayName("Sem as chaves, o item nasce sem efeitos nem requisitos, como antes")
    void semAsChaves() throws Exception {
        como(mestre, post(ITENS).content(corpo("Bota", ""))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.efeitos", hasSize(0)))
                .andExpect(jsonPath("$.requisitos", hasSize(0)));
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    @DisplayName("Efeito ou requisito inválido recusa o item inteiro, com a mensagem de hoje")
    void invalidoNaoGravaNada() throws Exception {
        var quem = authentication(new UsernamePasswordAuthenticationToken(
                mestre.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_MESTRE"))));
        String efeitoRuim = ",\"requisitos\":" + DOIS_REQUISITOS
                + ",\"efeitos\":[{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":2},{\"tipoEfeito\":\"BONUS_ESSENCIA\"}]";
        String requisitoRuim = ",\"efeitos\":" + DOIS_EFEITOS + ",\"requisitos\":[{\"tipo\":\"RACA\"}]";

        String[][] casos = {
                {corpo("Quebrado", efeitoRuim), "Informe o valor do efeito."},
                {corpo("Quebrado", requisitoRuim), "Escolha o que o requisito exige."}};
        // Sem a transação do teste, o desfazer é o do próprio pedido
        TestTransaction.flagForCommit();
        TestTransaction.end();

        for (String[] caso : casos) {
            String resposta = mockMvc.perform(post(ITENS).with(quem).contentType("application/json")
                            .content(caso[0]))
                    .andExpect(status().isBadRequest())
                    .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
            assertThat(resposta).contains(caso[1]);

            String lista = mockMvc.perform(get(ITENS).with(quem).param("jogoId", jogo.getId().toString())
                            .param("nomeQuery", "Quebrado"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat((Integer) JsonPath.read(lista, "$.content.length()")).isZero();
        }
    }

    @Test
    @DisplayName("PUT do requisito: Mestre edita, Jogador recebe 403 e requisito de outro item é recusado")
    void editarRequisito() throws Exception {
        Long id = criarEObterId(ITENS, corpo("Capa", ",\"requisitos\":" + DOIS_REQUISITOS));
        Long outro = criarEObterId(ITENS, corpo("Luva", ""));
        Number req = ler(como(mestre, get(ITENS + "/{id}/requisitos", id)), "$[0].id");
        String rota = ITENS + "/{id}/requisitos/{req}";
        String novo = "{\"tipo\":\"CLASSE\",\"alvo\":\"Guerreiro\"}";

        como(jogador, put(rota, id, req).content(novo)).andExpect(status().isForbidden());
        como(mestre, put(rota, outro, req).content(novo)).andExpect(status().isBadRequest());
        como(mestre, put(rota, id, 999999).content(novo)).andExpect(status().isNotFound());
        como(mestre, put(rota, id, req).content("{\"tipo\":\"RACA\"}")).andExpect(status().isBadRequest());
        como(mestre, put(rota, id, req).content(novo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("CLASSE"))
                .andExpect(jsonPath("$.alvo").value("Guerreiro"))
                .andExpect(jsonPath("$.valorMinimo").doesNotExist());
    }

    private String corpo(String nome, String extra) throws Exception {
        String lista = como(mestre, get(ITENS).param("jogoId", jogo.getId().toString()))
                .andReturn().getResponse().getContentAsString();
        Number item = JsonPath.read(lista, "$.content[0].id");
        String modelo = como(mestre, get(ITENS + "/{id}", item))
                .andReturn().getResponse().getContentAsString();
        return ("{\"jogoId\":%d,\"nome\":\"%s\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,"
                + "\"nivelMinimo\":1,\"ordemExibicao\":900%s}").formatted(jogo.getId(), nome,
                JsonPath.<Number>read(modelo, "$.raridadeId").longValue(),
                JsonPath.<Number>read(modelo, "$.tipoId").longValue(), extra);
    }
}
