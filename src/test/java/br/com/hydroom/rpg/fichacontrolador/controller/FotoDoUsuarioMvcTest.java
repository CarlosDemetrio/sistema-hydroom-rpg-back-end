package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Foto do usuário: contrato e permissão")
class FotoDoUsuarioMvcTest extends ContratoMvcTestBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};
    private static final String GOOGLE = "https://lh3.google.com/foto";
    private static final String ARQUIVO = "/api/v1/usuarios/{id}/foto/arquivo";

    @MockitoBean private ArmazenamentoImagens armazenamento;

    @BeforeEach
    void entrarNoJogo() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        jogador.setImagemUrl(GOOGLE);
        jogador = usuarioRepository.save(jogador);
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(PNG), PNG.length)));
    }

    private ResultActions enviar(Usuario usuario, byte[] conteudo) throws Exception {
        sincronizar();
        return mockMvc.perform(multipart("/api/v1/usuarios/me/foto")
                .file(new MockMultipartFile("arquivo", "a.png", "image/png", conteudo))
                .with(authentication(new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))))));
    }

    private Usuario admin() {
        Usuario admin = criarUsuario("Admin", "ADMIN");
        admin.tornarAdminAtivo();
        admin.setRole("ADMIN"); // o teste monta a authority a partir deste campo
        return admin;
    }

    @Test
    @DisplayName("Envia, aparece no perfil e nos participantes, tira e volta à do Google")
    void enviaETira() throws Exception {
        como(jogador, get("/api/v1/usuarios/me")).andExpect(jsonPath("$.imagemUrl").value(GOOGLE))
                .andExpect(jsonPath("$.fotoPropria").value(false));

        String url = ler(enviar(jogador, PNG).andExpect(status().isCreated())
                .andExpect(jsonPath("$.chave").doesNotExist()), "$.url");
        assertThat(url).matches("/api/v1/usuarios/" + jogador.getId() + "/foto/arquivo\\?v=[0-9a-f-]{12}");

        como(jogador, get("/api/v1/usuarios/me")).andExpect(jsonPath("$.imagemUrl").value(url))
                .andExpect(jsonPath("$.fotoPerfil").value(url))
                .andExpect(jsonPath("$.fotoPropria").value(true));
        como(mestre, get("/api/v1/jogos/{j}/participantes", jogo.getId()))
                .andExpect(jsonPath("$[?(@.usuarioId == " + jogador.getId() + ")].fotoUrl").value(url));
        List<String> doAdmin = ler(como(admin(), get("/api/v1/admin/usuarios?size=100")), "$..imagemUrl");
        assertThat(doAdmin).contains(url);

        como(jogador, delete("/api/v1/usuarios/me/foto")).andExpect(status().isNoContent());
        como(jogador, get("/api/v1/usuarios/me")).andExpect(jsonPath("$.imagemUrl").value(GOOGLE))
                .andExpect(jsonPath("$.fotoPropria").value(false));
        como(jogador, get(ARQUIVO, jogador.getId())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Quem não está aprovado no jogo aparece com a do Google, que o Mestre consegue abrir")
    void participanteNaoAprovado() throws Exception {
        enviar(jogador, PNG).andExpect(status().isCreated());
        String caminho = "$[?(@.usuarioId == " + jogador.getId() + ")].fotoUrl";
        for (StatusParticipante situacao : List.of(StatusParticipante.PENDENTE, StatusParticipante.REJEITADO,
                StatusParticipante.BANIDO)) {
            var participacao = participanteRepository.findByUsuarioIdNotDeleted(jogador.getId()).getFirst();
            participacao.setStatus(situacao);
            sincronizar();
            como(mestre, get("/api/v1/jogos/{j}/participantes", jogo.getId()))
                    .andExpect(jsonPath(caminho).value(GOOGLE));
        }
    }

    @Test
    @DisplayName("Sem foto nenhuma vem nulo; arquivo inválido é recusado")
    void semFoto() throws Exception {
        como(mestre, get("/api/v1/usuarios/me")).andExpect(jsonPath("$.imagemUrl").value((Object) null));
        como(mestre, get("/api/v1/jogos/{j}/participantes", jogo.getId()))
                .andExpect(jsonPath("$[?(@.usuarioId == " + mestre.getId() + ")].fotoUrl").value((Object) null));
        como(mestre, delete("/api/v1/usuarios/me/foto")).andExpect(status().isNoContent());
        enviar(mestre, "<svg/>".getBytes()).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Vê o arquivo: a própria pessoa, jogo em comum aprovado e ADMIN; o resto recebe 404")
    void quemVe() throws Exception {
        enviar(jogador, PNG).andExpect(status().isCreated());
        Usuario pendente = criarUsuario("Pendente no jogo", "JOGADOR");
        participar(jogo, pendente, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        Usuario estranho = criarUsuario("Estranho", "MESTRE");
        criarJogo(estranho, "Outro jogo " + java.util.UUID.randomUUID());

        for (Usuario quem : List.of(jogador, mestre, admin())) {
            como(quem, get(ARQUIVO, jogador.getId())).andExpect(status().isOk())
                    .andExpect(content().bytes(PNG))
                    .andExpect(header().string("Cache-Control", "max-age=31536000, private, immutable"));
        }
        for (Usuario quem : List.of(pendente, estranho)) {
            String comFoto = como(quem, get(ARQUIVO, jogador.getId())).andExpect(status().isNotFound())
                    .andReturn().getResponse().getContentAsString();
            String inexistente = como(quem, get(ARQUIVO, 999999)).andExpect(status().isNotFound())
                    .andReturn().getResponse().getContentAsString();
            assertThat((String) com.jayway.jsonpath.JsonPath.read(comFoto, "$.message"))
                    .isEqualTo("Imagem não encontrada: " + jogador.getId());
            assertThat((String) com.jayway.jsonpath.JsonPath.read(inexistente, "$.message"))
                    .isEqualTo("Imagem não encontrada: 999999");
        }
        // O login do pedido anterior continua no teste
        org.springframework.security.test.context.TestSecurityContextHolder.clearContext();
        mockMvc.perform(get(ARQUIVO, jogador.getId())).andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Conta pendente ou banida não envia nem tira")
    void contaNaoLiberada() throws Exception {
        for (UsuarioStatus situacao : List.of(UsuarioStatus.PENDENTE, UsuarioStatus.BANIDO)) {
            jogador.setStatus(situacao);
            jogador = usuarioRepository.save(jogador);
            enviar(jogador, PNG).andExpect(status().isForbidden());
            como(jogador, delete("/api/v1/usuarios/me/foto")).andExpect(status().isForbidden());
        }
    }
}
