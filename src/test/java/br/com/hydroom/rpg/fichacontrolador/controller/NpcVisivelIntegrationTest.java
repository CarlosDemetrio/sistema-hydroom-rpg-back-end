package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaImagemRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import com.jayway.jsonpath.JsonPath;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O Jogador vê só nome e imagem do NPC enquanto o Mestre não libera os números. */
@DisplayName("NPC visível sem números liberados")
class NpcVisivelIntegrationTest extends ContratoMvcTestBase {

    private static final String[] TRAVADO = {"id", "jogoId", "nome", "isNpc", "jogadorTemAcessoStats",
            "avatarImagemId"};

    @MockitoBean private ArmazenamentoImagens armazenamento;
    @MockitoSpyBean private FichaImagemRepository imagemRepository;

    @Autowired @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapeamento;

    private Long npc;
    private Long avatar;
    private Long galeria;

    @BeforeEach
    void montar() throws Exception {
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(new byte[]{1}), 1)));
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        npc = criarNpc("Vilão", true);
        avatar = imagem(npc, TipoImagem.AVATAR);
        galeria = imagem(npc, TipoImagem.GALERIA);
    }

    @Test
    @DisplayName("Travado: na lista e por id só saem nome e imagem; o Mestre vê tudo")
    void travado() throws Exception {
        for (Map<String, Object> visto : List.of(naLista(npc), porId(jogador, npc))) {
            assertThat(preenchidos(visto)).containsExactlyInAnyOrder(TRAVADO);
            assertThat(visto).containsEntry("nome", "Vilão").containsEntry("isNpc", true)
                    .containsEntry("jogadorTemAcessoStats", false)
                    .containsEntry("avatarImagemId", avatar.intValue());
        }
        assertThat(porId(mestre, npc))
                .containsKeys("racaNome", "classeNome", "status", "descricao", "nivel")
                .containsEntry("descricao", "Segredo").containsEntry("avatarImagemId", avatar.intValue());
        assertThat(preenchidos(porId(mestre, npc))).contains("racaNome", "classeNome", "status", "nivel");
        como(jogador, get("/api/v1/fichas/{id}/resumo", npc)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Liberado: o Jogador vê a ficha como antes, na lista e por id")
    void liberado() throws Exception {
        liberar(npc);

        for (Map<String, Object> visto : List.of(naLista(npc), porId(jogador, npc))) {
            assertThat(preenchidos(visto)).contains("racaNome", "classeNome", "status", "nivel", "descricao",
                    "avatarImagemId");
        }
        assertThat(naLista(npc)).containsEntry("jogadorTemAcessoStats", true);
    }

    @Test
    @DisplayName("Escondido não aparece na lista nem por id, e o avatar não abre")
    void escondido() throws Exception {
        Long outro = criarNpc("Sombra", false);
        Long rosto = imagem(outro, TipoImagem.AVATAR);

        assertThat(lista(jogador)).extracting(f -> f.get("nome")).containsExactly("Vilão");
        como(jogador, get("/api/v1/fichas/{id}", outro)).andExpect(status().isNotFound());
        arquivo(outro, rosto).andExpect(status().isNotFound());

        // Liberado só para este jogador, sem estar visível a todos: ele vê
        liberar(outro);
        arquivo(outro, rosto).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Do NPC visível o Jogador baixa só o avatar e a miniatura")
    void soOAvatar() throws Exception {
        for (int vez = 0; vez < 2; vez++) {
            arquivo(npc, avatar).andExpect(status().isOk());
            como(jogador, get("/api/v1/fichas/{f}/imagens/{i}/arquivo?tamanho=miniatura", npc, avatar))
                    .andExpect(status().isOk());
            arquivo(npc, galeria).andExpect(status().isForbidden());
            como(jogador, get("/api/v1/fichas/{f}/imagens", npc)).andExpect(status().isForbidden());
            como(jogador, delete("/api/v1/fichas/{f}/imagens/{i}", npc, avatar)).andExpect(status().isForbidden());
            liberar(npc);
        }

        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        como(estranho, get("/api/v1/fichas/{f}/imagens/{i}/arquivo", npc, avatar))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("A lista inteira busca os avatares numa consulta só; sem avatar sai nulo")
    void avataresNumaConsulta() throws Exception {
        Long semAvatar = criarNpc("Anônimo", true);
        imagem(semAvatar, TipoImagem.GALERIA);
        Long comAvatar = criarNpc("Guarda", true);
        Long rosto = imagem(comAvatar, TipoImagem.AVATAR);

        for (Usuario quem : List.of(jogador, mestre)) {
            clearInvocations(imagemRepository);
            String url = quem == mestre ? "/api/v1/jogos/{j}/npcs" : "/api/v1/jogos/{j}/fichas";
            List<Map<String, Object>> fichas = ler(como(quem, get(url, jogo.getId()))
                    .andExpect(status().isOk()), "$");
            assertThat(fichas).extracting(f -> f.get("nome"), f -> f.get("avatarImagemId"))
                    .containsExactlyInAnyOrder(
                            org.assertj.core.groups.Tuple.tuple("Vilão", avatar.intValue()),
                            org.assertj.core.groups.Tuple.tuple("Anônimo", null),
                            org.assertj.core.groups.Tuple.tuple("Guarda", rosto.intValue()));
            verify(imagemRepository, times(1)).findAvatares(any());
            verify(imagemRepository, never()).findByFichaIdAndTipoImagem(any(), any());
        }
    }

    @Test
    @DisplayName("Escondido responde como ficha que não existe em todas as rotas da ficha")
    void escondidoComoInexistente() throws Exception {
        Long escondido = criarNpc("Sombra", false);
        long inexistente = 999_999_999L;
        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        Usuario outroMestre = criarUsuario("Outro Mestre", "MESTRE");

        List<String> diferentes = new ArrayList<>();
        int rotas = 0;
        for (var rota : mapeamento.getHandlerMethods().keySet()) {
            for (String padrao : rota.getPatternValues()) {
                if (!padrao.startsWith("/api/v1/fichas/{")) {
                    continue;
                }
                for (var metodo : rota.getMethodsCondition().getMethods()) {
                    rotas++;
                    for (Usuario quem : List.of(jogador, estranho, outroMestre)) {
                        String visto = pedir(quem, metodo.name(), padrao, escondido);
                        String nada = pedir(quem, metodo.name(), padrao, inexistente);
                        if (!visto.equals(nada)) {
                            diferentes.add(quem.getNome() + " " + metodo + " " + padrao + ": " + visto
                                    + " x " + nada);
                        }
                    }
                }
            }
        }
        assertThat(rotas).isGreaterThan(50);
        assertThat(diferentes).isEmpty();
        como(jogador, get("/api/v1/fichas/{id}/resumo", escondido)).andExpect(status().isNotFound());
        como(mestre, get("/api/v1/fichas/{id}/resumo", escondido)).andExpect(status().isOk());
        como(criarUsuario("Admin", "ADMIN"), get("/api/v1/fichas/{id}/resumo", escondido))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("A lista do Jogador não faz mais consultas quando há mais NPCs")
    void consultasDaLista() throws Exception {
        liberar(npc);
        long comUm = consultasNaLista();
        for (int i = 0; i < 4; i++) {
            Long outro = criarNpc("Guarda " + i, true);
            if (i % 2 == 0) {
                liberar(outro);
            }
        }

        assertThat(consultasNaLista()).isEqualTo(comUm);
        assertThat(lista(jogador)).filteredOn(f -> Boolean.TRUE.equals(f.get("jogadorTemAcessoStats"))).hasSize(3);
    }

    // ==================== apoio ====================

    /** Status e mensagem, com o id trocado por um marcador; o corpo de sucesso entra inteiro. */
    private String pedir(Usuario quem, String metodo, String padrao, long ficha) throws Exception {
        String url = padrao.replaceFirst("\\{(id|fichaId)}", String.valueOf(ficha))
                .replaceAll("\\{[^}]+}", "888888888");
        var pedido = padrao.endsWith("/imagens") && metodo.equals("POST")
                ? multipart(url).file("arquivo", new byte[]{1}).param("tipoImagem", "GALERIA")
                : request(HttpMethod.valueOf(metodo), url).content("{}");
        sincronizar();
        var resposta = mockMvc.perform(pedido.contentType(padrao.endsWith("/imagens") && metodo.equals("POST")
                        ? "multipart/form-data" : "application/json")
                .with(authentication(new UsernamePasswordAuthenticationToken(quem.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole()))))))
                .andReturn().getResponse();
        String corpo = resposta.getContentAsString(StandardCharsets.UTF_8);
        String mensagem = corpo.startsWith("{") && corpo.contains("\"message\"")
                ? JsonPath.read(corpo, "$.message") : corpo;
        return resposta.getStatus() + " " + mensagem.replace(String.valueOf(ficha), "#");
    }

    private long consultasNaLista() throws Exception {
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        idas.clear();
        lista(jogador);
        return idas.getPrepareStatementCount();
    }

    private Long criarNpc(String nome, boolean visivel) throws Exception {
        return criarEObterId("/api/v1/jogos/{j}/npcs",
                ("{\"jogoId\":%d,\"nome\":\"%s\",\"visivelGlobalmente\":%s,\"descricao\":\"Segredo\","
                        + "\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d}")
                        .formatted(jogo.getId(), nome, visivel, atlas(), primeiro(ClassePersonagem.class),
                                primeiro(GeneroConfig.class), primeiro(IndoleConfig.class),
                                primeiro(PresencaConfig.class)),
                jogo.getId());
    }

    /** A primeira classe do jogo padrão é só desta raça. */
    private Long atlas() {
        return entityManager.createQuery("SELECT r.id FROM Raca r WHERE r.jogo.id = :jogo AND r.nome = 'Atlas'",
                Long.class).setParameter("jogo", jogo.getId()).getSingleResult();
    }

    private Long primeiro(Class<?> tipo) {
        return entityManager.createQuery("SELECT c.id FROM " + tipo.getSimpleName()
                        + " c WHERE c.jogo.id = :jogo ORDER BY c.id", Long.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
    }

    private Long imagem(Long ficha, TipoImagem tipo) {
        FichaImagem imagem = FichaImagem.builder().ficha(entityManager.find(Ficha.class, ficha))
                .chave("i-" + UUID.randomUUID()).chaveMiniatura("m").tipoImagem(tipo).build();
        entityManager.persist(imagem);
        sincronizar();
        return imagem.getId();
    }

    private void liberar(Long ficha) throws Exception {
        como(mestre, post("/api/v1/fichas/{id}/visibilidade", ficha)
                .content("{\"jogadoresIds\":[%d]}".formatted(jogador.getId()))).andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions arquivo(Long ficha, Long imagem) throws Exception {
        return como(jogador, get("/api/v1/fichas/{f}/imagens/{i}/arquivo", ficha, imagem));
    }

    private List<Map<String, Object>> lista(Usuario quem) throws Exception {
        return JsonPath.read(corpo(como(quem, get("/api/v1/jogos/{j}/fichas", jogo.getId()))
                .andExpect(status().isOk())), "$");
    }

    private Map<String, Object> naLista(Long ficha) throws Exception {
        return lista(jogador).stream().filter(f -> f.get("id").equals(ficha.intValue())).findFirst().orElseThrow();
    }

    private Map<String, Object> porId(Usuario quem, Long ficha) throws Exception {
        return JsonPath.read(corpo(como(quem, get("/api/v1/fichas/{id}", ficha)).andExpect(status().isOk())), "$");
    }

    private static String corpo(org.springframework.test.web.servlet.ResultActions resultado) throws IOException {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static Set<String> preenchidos(Map<String, Object> ficha) {
        Set<String> campos = new LinkedHashSet<>();
        ficha.forEach((campo, valor) -> {
            if (valor != null) {
                campos.add(campo);
            }
        });
        return campos;
    }
}
