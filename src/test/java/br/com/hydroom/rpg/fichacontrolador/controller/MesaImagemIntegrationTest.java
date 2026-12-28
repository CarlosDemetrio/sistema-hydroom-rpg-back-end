package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Mesa online: a imagem dos colegas")
class MesaImagemIntegrationTest extends ContratoMvcTestBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};
    private static final String MESA = "/api/v1/jogos/{j}/mesa";

    @MockitoBean private ArmazenamentoImagens armazenamento;

    private Usuario outro;
    private Long aria;
    private Long bram;
    private String avatar;
    private String galeria;

    @BeforeEach
    void montarMesa() throws Exception {
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(PNG), PNG.length)));
        outro = criarUsuario("Outro Contrato", "JOGADOR");
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participar(jogo, outro, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        aria = fichaDe(jogador, "Aria");
        bram = fichaDe(outro, "Bram");
        avatar = enviar(aria, "AVATAR", null);
        galeria = enviar(aria, "GALERIA", null);
        ligar(true);
    }

    private Long fichaDe(Usuario dono, String nome) throws Exception {
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"%s\",\"jogadorId\":%d}".formatted(jogo.getId(), nome, dono.getId()),
                jogo.getId());
        ativar(ficha);
        return ficha;
    }

    private void ativar(Long ficha) {
        sincronizar();
        entityManager.createNativeQuery("update fichas set status='ATIVA' where id=" + ficha).executeUpdate();
    }

    /** Devolve o endereço do arquivo, como as respostas o escrevem. */
    private String enviar(Long ficha, String tipo, Boolean soDoMestre) throws Exception {
        sincronizar();
        var pedido = multipart("/api/v1/fichas/{f}/imagens", ficha)
                .file(new MockMultipartFile("arquivo", "a.png", "image/png", PNG))
                .param("tipoImagem", tipo);
        if (soDoMestre != null) {
            pedido.param("soDoMestre", soDoMestre.toString());
        }
        String corpo = mockMvc.perform(pedido.with(authentication(new UsernamePasswordAuthenticationToken(
                        mestre.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + mestre.getRole()))))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.url");
    }

    private void ligar(boolean ligada) throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"partes\":{\"MESA_ONLINE\":" + ligada + "}}"))
                .andExpect(status().isOk());
    }

    private void mesa(Usuario quem, String acao, String corpo) throws Exception {
        como(quem, post(MESA + acao, jogo.getId()).content(corpo)).andExpect(status().is2xxSuccessful());
    }

    private void abrirComAria() throws Exception {
        mesa(mestre, "/abrir", "{}");
        mesa(jogador, "/entrar", "{\"fichaId\":" + aria + "}");
    }

    private int le(Usuario quem, String endereco) throws Exception {
        return como(quem, get(endereco)).andReturn().getResponse().getStatus();
    }

    private String estado(Usuario quem) throws Exception {
        return como(quem, get(MESA, jogo.getId())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private List<String> imagens(Usuario quem) throws Exception {
        return JsonPath.read(estado(quem), "$.pessoas[*].imagem");
    }

    @Test
    @DisplayName("o colega só vê o avatar com a mesa aberta e o dono nela; a galeria, nunca")
    void soComODonoNaMesa() throws Exception {
        assertThat(le(outro, avatar)).isEqualTo(403);

        mesa(mestre, "/abrir", "{}");
        assertThat(le(outro, avatar)).isEqualTo(403);

        mesa(jogador, "/entrar", "{\"fichaId\":" + aria + "}");
        assertThat(le(outro, avatar)).isEqualTo(200);
        assertThat(le(outro, avatar + "?tamanho=miniatura")).isEqualTo(200);
        assertThat(le(outro, galeria)).isEqualTo(403);
        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        assertThat(le(estranho, avatar)).isEqualTo(403);

        mesa(jogador, "/sair", "{}");
        assertThat(le(outro, avatar)).isEqualTo(403);
    }

    @Test
    @DisplayName("encerrada, vencida ou com a parte desligada, o colega deixa de ver")
    void mesaQueNaoVale() throws Exception {
        abrirComAria();
        ligar(false);
        assertThat(le(outro, avatar)).isEqualTo(403);
        ligar(true);
        assertThat(le(outro, avatar)).isEqualTo(200);

        sincronizar();
        entityManager.createQuery("update MesaOnline m set m.ultimaVisivelEm = :antes where m.jogoId = :jogo")
                .setParameter("antes", LocalDateTime.now().minusHours(13))
                .setParameter("jogo", jogo.getId())
                .executeUpdate();
        assertThat(le(outro, avatar)).isEqualTo(403);

        abrirComAria();
        assertThat(le(outro, avatar)).isEqualTo(200);
        mesa(mestre, "/encerrar", "{}");
        assertThat(le(outro, avatar)).isEqualTo(403);
    }

    @Test
    @DisplayName("a mesa traz o endereço da miniatura de quem tem avatar")
    void enderecoNaMesa() throws Exception {
        abrirComAria();
        mesa(outro, "/entrar", "{\"fichaId\":" + bram + "}");

        assertThat(imagens(outro)).containsExactly(avatar + "?tamanho=miniatura");
        assertThat(imagens(mestre)).containsExactly(avatar + "?tamanho=miniatura");
        assertThat(estado(outro)).doesNotContain(galeria);
    }

    @Test
    @DisplayName("com um NPC na mesa, o jogador não recebe imagem só do Mestre nem de NPC que não enxerga")
    void npcNaMesa() throws Exception {
        Long npc = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId()), jogo.getId());
        ativar(npc);
        String doNpc = enviar(npc, "AVATAR", null);
        mesa(mestre, "/abrir", "{}");
        mesa(mestre, "/entrar", "{\"fichaId\":" + npc + "}");
        mesa(outro, "/entrar", "{\"fichaId\":" + bram + "}");

        assertThat(imagens(outro)).isEmpty();
        // NPC que o jogador não enxerga não existe para ele
        assertThat(le(outro, doNpc)).isEqualTo(404);
        assertThat(imagens(mestre)).containsExactly(doNpc + "?tamanho=miniatura");

        sincronizar();
        entityManager.createQuery("update Ficha f set f.visivelGlobalmente = true where f.id = :id")
                .setParameter("id", npc).executeUpdate();
        assertThat(imagens(outro)).containsExactly(doNpc + "?tamanho=miniatura");
        assertThat(le(outro, doNpc)).isEqualTo(200);

        sincronizar();
        entityManager.createQuery("update FichaImagem i set i.soDoMestre = true where i.ficha.id = :id")
                .setParameter("id", npc).executeUpdate();
        assertThat(imagens(outro)).isEmpty();
        assertThat(le(outro, doNpc)).isEqualTo(404);
    }

    private void banir(Usuario quem) {
        sincronizar();
        entityManager.createQuery("update JogoParticipante p set p.status = :banido "
                        + "where p.jogo.id = :jogo and p.usuario.id = :usuario")
                .setParameter("banido", StatusParticipante.BANIDO)
                .setParameter("jogo", jogo.getId())
                .setParameter("usuario", quem.getId())
                .executeUpdate();
        sincronizar();
    }

    @Test
    @DisplayName("de quem foi banido com a mesa aberta, o avatar deixa de abrir para os colegas")
    void avatarDeBanido() throws Exception {
        abrirComAria();
        assertThat(le(outro, avatar)).isEqualTo(200);

        banir(jogador);

        assertThat(le(outro, avatar)).isEqualTo(403);
        assertThat(le(mestre, avatar)).isEqualTo(200);
    }

    @Test
    @DisplayName("a lista de fichas avisa o Mestre, e só ele, do personagem de conta banida")
    void listaAvisaOMestre() throws Exception {
        banir(jogador);

        String doMestre = como(mestre, get("/api/v1/jogos/{j}/fichas", jogo.getId()))
                .andReturn().getResponse().getContentAsString();
        assertThat((List<Boolean>) JsonPath.read(doMestre, "$[?(@.id == " + aria + ")].contaBanida"))
                .containsExactly(true);
        assertThat((List<Boolean>) JsonPath.read(doMestre, "$[?(@.id == " + bram + ")].contaBanida"))
                .containsExactly((Boolean) null);
        String doJogador = como(outro, get("/api/v1/jogos/{j}/fichas", jogo.getId()))
                .andReturn().getResponse().getContentAsString();
        assertThat((List<Boolean>) JsonPath.read(doJogador, "$[*].contaBanida")).containsOnlyNulls();
    }

    @Test
    @DisplayName("a chamada recusa o personagem de conta banida, com mensagem clara")
    void chamadaRecusaBanido() throws Exception {
        mesa(mestre, "/abrir", "{}");
        banir(jogador);

        var resposta = como(mestre, post(MESA + "/pedidos", jogo.getId()).content(
                "{\"chave\":\"chamada-1\",\"fichaIds\":[%d],\"tipo\":\"LIVRE\",\"livre\":{\"grupos\":[{\"faces\":20,\"quantos\":1}],\"soma\":0}}"
                        .formatted(aria)));

        resposta.andExpect(status().is4xxClientError());
        assertThat(resposta.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("Aria é de uma conta banida");
    }
}
