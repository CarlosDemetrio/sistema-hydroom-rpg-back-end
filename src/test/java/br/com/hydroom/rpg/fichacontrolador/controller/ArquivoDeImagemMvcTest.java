package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.exception.ServicoNaoConfiguradoException;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Imagem pelo nosso endereço: contrato HTTP")
class ArquivoDeImagemMvcTest extends ContratoMvcTestBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};

    @MockitoBean private ArmazenamentoImagens armazenamento;

    private Long fichaId;

    @BeforeEach
    void criarFicha() throws Exception {
        fichaId = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId()), jogo.getId());
    }

    private ResultActions enviar() throws Exception {
        sincronizar();
        return mockMvc.perform(multipart("/api/v1/fichas/{f}/imagens", fichaId)
                .file(new MockMultipartFile("arquivo", "a.png", "image/png", PNG))
                .param("tipoImagem", "GALERIA")
                .with(authentication(new UsernamePasswordAuthenticationToken(mestre.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + mestre.getRole()))))));
    }

    @Test
    @DisplayName("A resposta traz url e urlMiniatura, e o arquivo sai em fluxo, privado e com cache longo")
    void arquivoPeloNossoEndereco() throws Exception {
        ResultActions envio = enviar().andExpect(status().isCreated());
        Long imagem = ((Number) ler(envio, "$.id")).longValue();
        String url = "/api/v1/fichas/" + fichaId + "/imagens/" + imagem + "/arquivo";
        envio.andExpect(jsonPath("$.url").value(url))
                .andExpect(jsonPath("$.urlMiniatura").value(url + "?tamanho=miniatura"))
                .andExpect(jsonPath("$.chave").doesNotExist());
        when(armazenamento.abrir(anyString())).thenReturn(Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(PNG), PNG.length)));

        como(mestre, get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().longValue(HttpHeaders.CONTENT_LENGTH, PNG.length))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "max-age=31536000, private, immutable"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    @DisplayName("Sem o R2 configurado o envio responde 503 com a mensagem combinada")
    void envioSemConfiguracao() throws Exception {
        doThrow(new ServicoNaoConfiguradoException("Envio de imagens ainda não configurado"))
                .when(armazenamento).guardar(anyString(), any());

        enviar().andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Envio de imagens ainda não configurado"));
    }
}
