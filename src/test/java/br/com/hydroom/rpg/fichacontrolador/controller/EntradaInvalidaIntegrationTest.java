package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.FormulaEvaluatorService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("Entrada inválida: código certo e texto em português")
class EntradaInvalidaIntegrationTest {

    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JogoService jogos;
    @Autowired private FormulaEvaluatorService formulas;

    private MockMvc mvc;
    private Long jogo;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        String email = UUID.randomUUID() + "@test.com";
        usuarios.save(Usuario.builder().nome("Mestre").email(email).provider("google").providerId(email)
                .role("MESTRE").tipoUsuario(TipoUsuario.ADMIN).build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(email, "n/a",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        jogo = jogos.criarJogo(CriarJogoRequest.builder().nome("Mesa " + email).build()).getId();
    }

    private MockHttpServletRequestBuilder importacao(String genero) {
        String vazias = String.join(",", List.of("atributos", "tiposAptidao", "aptidoes", "bonus", "classes",
                "dadosProspeccao", "indoles", "membrosCorpo", "niveis", "presencas", "racas", "vantagens")
                .stream().map(l -> "\"" + l + "\":[]").toList());
        return post("/api/v1/jogos/{id}/config/import", jogo).contentType(MediaType.APPLICATION_JSON)
                .content("{" + vazias + ",\"generos\":[" + genero + "]}");
    }

    /** Um pedido por teste: a falha ao gravar inutiliza a sessão da transação do teste. */
    private static Stream<String> generosInvalidos() {
        return Stream.of("{\"nome\":\"\"}", "{\"nome\":\"" + "x".repeat(2000) + "\"}", "null",
                "{\"nome\":\"Zz\",\"descricao\":\"" + "x".repeat(5000) + "\"}");
    }

    @ParameterizedTest
    @MethodSource("generosInvalidos")
    @DisplayName("Importação com nome vazio, texto longo ou item nulo: 400")
    void importacaoInvalida(String genero) throws Exception {
        mvc.perform(importacao(genero)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos"));
    }

    @Test
    @DisplayName("Jogo que não existe: 404 ao editar, ativar e excluir")
    void jogoInexistente() throws Exception {
        mvc.perform(put("/api/v1/jogos/999999").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Novo nome\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/jogos/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Mensagem de biblioteca não aparece na resposta")
    void mensagemDeBiblioteca() throws Exception {
        mvc.perform(get("/api/v1/admin/usuarios").param("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"nivel +", "* 2", "(nivel", "nivel $ 2"})
    @DisplayName("Fórmula incompleta é recusada, com texto em português")
    void formulaInvalida(String formula) {
        var resultado = formulas.validarFormula(formula, Set.of("nivel"));

        assertThat(resultado.valid()).isFalse();
        assertThat(resultado.erroSintaxe()).startsWith("Fórmula inválida")
                .doesNotContainIgnoringCase("operand").doesNotContainIgnoringCase("unable")
                .doesNotContainIgnoringCase("invalid ").doesNotContainIgnoringCase("mismatched");
        assertThat(formulas.isValid(formula, "nivel")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"nivel + 1", "10 / (nivel - 2)", "MIN(nivel, 3)", "-nivel", "sqrt(nivel - 5)"})
    @DisplayName("Fórmula inteira continua aceita, mesmo dividindo por zero no ensaio")
    void formulaValida(String formula) {
        assertThat(formulas.validarFormula(formula, Set.of("nivel")).valid()).isTrue();
        assertThat(formulas.isValid(formula, "nivel")).isTrue();
    }

    @Test
    @DisplayName("Vantagem com fórmula incompleta não é gravada")
    void vantagemComFormulaIncompleta() throws Exception {
        mvc.perform(post("/api/v1/configuracoes/vantagens").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jogoId\":" + jogo + ",\"nome\":\"Zz\",\"formulaCusto\":\"nivel +\",\"nivelMaximo\":1,"
                                + "\"tipoVantagem\":\"VANTAGEM\",\"ordemExibicao\":99}"))
                .andExpect(status().is4xxClientError())
                .andExpect(content().string(containsString("Fórmula inválida")))
                .andExpect(content().string(not(containsString("operand"))));
    }

    @Test
    @DisplayName("Arquivo recusado não repete o tipo enviado")
    void tipoDeArquivo() {
        assertThat(org.assertj.core.api.Assertions.catchThrowable(() ->
                br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivoDeImagem.de(
                        new MockMultipartFile("arquivo", "a", "text/<script>", new byte[]{1}))))
                .hasMessage("Tipo de arquivo não permitido. Tipos aceitos: JPEG, PNG, WebP, GIF");
    }
}
