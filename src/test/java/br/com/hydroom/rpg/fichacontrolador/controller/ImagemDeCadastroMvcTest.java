package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Imagem de raças e itens: contrato HTTP")
class ImagemDeCadastroMvcTest extends ContratoMvcTestBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};
    private static final String CONFIG = "/api/v1/configuracoes/";

    @MockitoBean private ArmazenamentoImagens armazenamento;

    @BeforeEach
    void entrarNoJogo() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(PNG), PNG.length)));
    }

    private Long primeiro(String cadastro) {
        String entidade = (cadastro.equals("racas") ? Raca.class : ItemConfig.class).getSimpleName();
        return entityManager.createQuery(
                        "select c.id from " + entidade + " c where c.jogo.id = :jogo order by c.id", Long.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
    }

    private ResultActions enviar(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario, String cadastro, Long id,
                                 byte[] conteudo) throws Exception {
        sincronizar();
        return mockMvc.perform(multipart(CONFIG + cadastro + "/{id}/imagem", id)
                .file(new MockMultipartFile("arquivo", "a.png", "image/png", conteudo))
                .with(authentication(new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))))));
    }

    private ResultActions ver(String cadastro, Long id) throws Exception {
        return como(mestre, get(CONFIG + cadastro + "/{id}", id)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"racas", "itens"})
    @DisplayName("Põe, troca e tira; o PUT dos dados não mexe na imagem")
    void poeTrocaETira(String cadastro) throws Exception {
        Long id = primeiro(cadastro);
        ver(cadastro, id).andExpect(jsonPath("$.imagem").value((Object) null));
        como(mestre, delete(CONFIG + cadastro + "/{id}/imagem", id)).andExpect(status().isNoContent());
        como(mestre, get(CONFIG + cadastro + "/{id}/imagem/arquivo", id)).andExpect(status().isNotFound());

        ResultActions envio = enviar(mestre, cadastro, id, PNG).andExpect(status().isCreated())
                .andExpect(jsonPath("$.chave").doesNotExist());
        String url = ler(envio, "$.url");
        assertThat(url).matches(CONFIG + cadastro + "/" + id + "/imagem/arquivo\\?v=[0-9a-f-]{12}");
        envio.andExpect(jsonPath("$.urlMiniatura").value(url + "&tamanho=miniatura"));
        ver(cadastro, id).andExpect(jsonPath("$.imagem.url").value(url))
                .andExpect(jsonPath("$.imagem.urlMiniatura").value(url + "&tamanho=miniatura"))
                .andExpect(jsonPath("$.imagem.chave").doesNotExist());

        String outra = ler(enviar(mestre, cadastro, id, PNG).andExpect(status().isCreated()), "$.url");
        assertThat(outra).isNotEqualTo(url);
        como(mestre, put(CONFIG + cadastro + "/{id}", id).content("{\"nome\":\"Renomeado\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.imagem.url").value(outra));
        ver(cadastro, id).andExpect(jsonPath("$.imagem.url").value(outra));

        como(mestre, delete(CONFIG + cadastro + "/{id}/imagem", id)).andExpect(status().isNoContent());
        ver(cadastro, id).andExpect(jsonPath("$.imagem").value((Object) null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"racas", "itens"})
    @DisplayName("Jogador baixa e não muda; quem é de outro jogo não faz nada")
    void quemPode(String cadastro) throws Exception {
        Long id = primeiro(cadastro);
        String url = ler(enviar(mestre, cadastro, id, PNG), "$.url");

        como(jogador, get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "max-age=31536000, private, immutable"));
        enviar(jogador, cadastro, id, PNG).andExpect(status().isForbidden());
        como(jogador, delete(CONFIG + cadastro + "/{id}/imagem", id)).andExpect(status().isForbidden());

        var estranho = criarUsuario("Mestre de fora", "MESTRE");
        como(estranho, get(url)).andExpect(status().isForbidden());
        enviar(estranho, cadastro, id, PNG).andExpect(status().isForbidden());
        como(estranho, delete(CONFIG + cadastro + "/{id}/imagem", id)).andExpect(status().isForbidden());
        ver(cadastro, id).andExpect(jsonPath("$.imagem.url").value(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {"racas", "itens"})
    @DisplayName("Arquivo inválido ou grande demais é recusado como na galeria, sem guardar nada")
    void recusas(String cadastro) throws Exception {
        Long id = primeiro(cadastro);
        enviar(mestre, cadastro, id, "texto".getBytes()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Tipo de arquivo não permitido. Tipos aceitos: JPEG, PNG, WebP, GIF"));
        enviar(mestre, cadastro, id, new byte[10 * 1024 * 1024 + 1]).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Arquivo excede o tamanho máximo de 10 MB"));
        como(mestre, post(CONFIG + cadastro + "/{id}/imagem", id)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Arquivo de imagem é obrigatório"));
        verify(armazenamento, never()).guardar(anyString(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Corda"})
    @DisplayName("Mochila e catálogo trazem imagem e descrição; item próprio traz as duas nulas")
    void mochila(String proprio) throws Exception {
        Long item = primeiro("itens");
        como(mestre, put(CONFIG + "itens/{id}", item).content("{\"descricao\":\"Lâmina antiga\"}"))
                .andExpect(status().isOk());
        String url = ler(enviar(mestre, "itens", item, PNG), "$.url");
        como(jogador, get(CONFIG + "itens?jogoId={j}&size=200", jogo.getId()))
                .andExpect(jsonPath("$.content[?(@.id == %d)].descricao".formatted(item)).value("Lâmina antiga"))
                .andExpect(jsonPath("$.content[?(@.id == %d)].imagem.url".formatted(item)).value(url));

        Long ficha = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId()), jogo.getId());
        como(mestre, post("/api/v1/fichas/{f}/itens", ficha).content("{\"itemConfigId\":%d}".formatted(item)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descricao").value("Lâmina antiga"))
                .andExpect(jsonPath("$.imagem.url").value(url));
        Long raridade = entityManager.createQuery(
                        "select r.id from RaridadeItemConfig r where r.jogo.id = :jogo order by r.id", Long.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
        como(mestre, post("/api/v1/fichas/{f}/itens/customizado", ficha)
                .content("{\"nome\":\"%s\",\"raridadeId\":%d,\"peso\":1}".formatted(proprio, raridade)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descricao").value((Object) null))
                .andExpect(jsonPath("$.imagem").value((Object) null));
    }
}
