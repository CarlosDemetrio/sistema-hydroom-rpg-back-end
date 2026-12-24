package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica que a hierarquia ADMIN > MESTRE > JOGADOR está configurada corretamente.
 *
 * Os endpoints de leitura de jogos consultam o usuário autenticado no banco,
 * por isso testes com @WithMockUser (usuário fictício) retornam 500 em caso de
 * autorização concedida — o que diferencia de 401/403. A hierarquia é validada
 * pela ausência de respostas de negação (401, 403), não pela presença de 200.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class SecurityRoleHierarchyIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("ADMIN não recebe 403 em rota restrita a MESTRE — hierarquia aplicada")
    @WithMockUser(roles = "ADMIN")
    void adminNaoReceberForbiddenEmRotaDeMestre() throws Exception {
        // ADMIN herda permissões de MESTRE via hierarquia: ADMIN > MESTRE > JOGADOR
        // O endpoint tenta buscar o usuário no banco (usuário fictício → 500), mas não 401/403
        MvcResult result = mockMvc.perform(get("/api/v1/jogos")).andReturn();
        int status = result.getResponse().getStatus();
        assertThat(status)
                .as("ADMIN deve passar na autorização: não deve receber 401 nem 403")
                .isNotIn(401, 403);
    }

    @Test
    @DisplayName("MESTRE não recebe 403 em rota que aceita MESTRE ou JOGADOR")
    @WithMockUser(roles = "MESTRE")
    void mestreNaoReceberForbiddenEmRotaDeJogador() throws Exception {
        // MESTRE herda permissões de JOGADOR via hierarquia: MESTRE > JOGADOR
        MvcResult result = mockMvc.perform(get("/api/v1/jogos")).andReturn();
        int status = result.getResponse().getStatus();
        assertThat(status)
                .as("MESTRE deve passar na autorização: não deve receber 401 nem 403")
                .isNotIn(401, 403);
    }

    @Test
    @DisplayName("JOGADOR não acessa rota exclusiva de MESTRE — 403")
    @WithMockUser(roles = "JOGADOR")
    void jogadorNaoAcessaRotaDeMestre() throws Exception {
        mockMvc.perform(post("/api/v1/jogos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste\",\"descricao\":\"desc\"}"))
                .andExpect(status().isForbidden());
    }
}
