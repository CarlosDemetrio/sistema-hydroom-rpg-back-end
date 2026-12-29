package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.TestSecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-152 - a conta guarda a aparência: contrato e permissão")
class PreferenciasDoUsuarioMvcTest extends ContratoMvcTestBase {

    private static final String ROTA = "/api/v1/usuarios/me/preferencias";
    private static final String TUDO = """
            {"tema":"animus","aparencia":"escuro","dado":{"modelo":"classico","corDado":"#00aa00","corNumero":"#ffffff"}}""";

    @Test
    @DisplayName("Nunca escolheu: o campo vem, e vem nulo")
    void semEscolha() throws Exception {
        Map<String, Object> me = ler(como(jogador, get("/api/v1/usuarios/me")), "$");

        assertThat(me).containsEntry("preferencias", null);
    }

    @Test
    @DisplayName("O que o PUT grava volta no /me; os outros não recebem")
    void gravaELe() throws Exception {
        como(jogador, put(ROTA).content(TUDO)).andExpect(status().isOk())
                .andExpect(jsonPath("$.tema").value("animus"))
                .andExpect(jsonPath("$.dado.corDado").value("#00aa00"));
        como(jogador, put(ROTA).content("{\"aparencia\":\"aparelho\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.tema").value("animus"));

        como(jogador, get("/api/v1/usuarios/me"))
                .andExpect(jsonPath("$.preferencias.tema").value("animus"))
                .andExpect(jsonPath("$.preferencias.aparencia").value("aparelho"))
                .andExpect(jsonPath("$.preferencias.dado.modelo").value("classico"))
                .andExpect(jsonPath("$.preferencias.dado.corNumero").value("#ffffff"));
        como(mestre, get("/api/v1/usuarios/me")).andExpect(jsonPath("$.preferencias").value((Object) null));
    }

    @Test
    @DisplayName("Valor fora do formato responde 400 e nada é gravado")
    void formatoInvalido() throws Exception {
        for (String corpo : List.of(
                "{\"tema\":\"Tema Com Espaço\"}",
                "{\"aparencia\":\"roxo\"}",
                "{\"dado\":{\"modelo\":\"classico\",\"corDado\":\"vermelho\",\"corNumero\":\"#ffffff\"}}",
                "{\"dado\":{\"modelo\":\"classico\",\"corDado\":\"#00aa00\"}}")) {
            como(jogador, put(ROTA).content(corpo)).andExpect(status().isBadRequest());
        }
        como(jogador, get("/api/v1/usuarios/me")).andExpect(jsonPath("$.preferencias").value((Object) null));
    }

    @Test
    @DisplayName("Sem login, recusa")
    void semLogin() throws Exception {
        TestSecurityContextHolder.clearContext();

        mockMvc.perform(put(ROTA).contentType("application/json").content(TUDO))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("A lista do administrador não traz a aparência de ninguém")
    void listaDoAdministradorSemPreferencias() throws Exception {
        como(jogador, put(ROTA).content(TUDO)).andExpect(status().isOk());
        Usuario admin = criarUsuario("Admin", "ADMIN");
        admin.tornarAdminAtivo();
        admin.setRole("ADMIN"); // o teste monta a authority a partir deste campo

        String lista = como(admin, get("/api/v1/admin/usuarios?size=100")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(lista).contains(jogador.getEmail()).doesNotContain("preferencias", "animus");
    }
}
