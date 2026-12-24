package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-21, BE-41, BE-42 e BE-45")
class AcrescimosContratoIntegrationTest extends ContratoMvcTestBase {

    @Test
    void mestreSaiEEntraDeNovoComoJogador() throws Exception {
        String base = "/api/v1/jogos/{j}/participantes/";
        como(mestre, post(base + "entrar-como-jogador", jogo.getId())).andExpect(status().is2xxSuccessful());
        como(mestre, delete(base + "sair-como-jogador", jogo.getId())).andExpect(status().is2xxSuccessful());
        como(mestre, post(base + "entrar-como-jogador", jogo.getId()))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.status").value("APROVADO"));
    }

    @Test
    void erroDeClasseInteiraViraQuatrocentos() {
        var binding = new BeanPropertyBindingResult(new Object(), "pedido");
        binding.addError(new ObjectError("pedido", "combinação inválida"));
        var excecao = mock(MethodArgumentNotValidException.class);
        when(excecao.getBindingResult()).thenReturn(binding);

        var resposta = new GlobalExceptionHandler()
                .handleValidationException(excecao, new MockHttpServletRequest());

        assertThat(resposta.getStatusCode().value()).isEqualTo(400);
        assertThat(resposta.getBody().getErrors()).containsEntry("pedido", "combinação inválida");
    }

    @Test
    void semJogoAtivoRetorna404() throws Exception {
        como(criarUsuario("Mestre sem jogo", "MESTRE"), get("/api/v1/jogos/ativo")).andExpect(status().isNotFound());
    }

    @Test
    void nomeCurtoDeJogoRetorna400() throws Exception {
        como(mestre, post("/api/v1/jogos").content("{\"nome\":\"ab\"}")).andExpect(status().isBadRequest());
        como(mestre, post("/api/v1/jogos/{id}/duplicar", jogo.getId()).content("{\"novoNome\":\"ab\"}"))
                .andExpect(status().isBadRequest());
    }
}
