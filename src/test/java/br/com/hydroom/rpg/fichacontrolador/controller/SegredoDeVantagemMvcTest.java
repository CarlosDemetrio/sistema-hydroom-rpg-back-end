package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Insólitus secreto não chega ao jogador")
class SegredoDeVantagemMvcTest extends ContratoMvcTestBase {

    private static final String SEGREDO = "Olho Que Ninguém Conhece";
    private static final String SIGLA = "ZQKW";
    private static final String VANTAGENS = "/api/v1/configuracoes/vantagens";

    @Autowired private VantagemConfigRepository vantagens;
    @Autowired private ConfiguracaoClasseRepository classes;
    @Autowired private ConfiguracaoRacaRepository racas;
    @Autowired private ItemConfigRepository itens;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping rotas;

    private VantagemConfig secreta;
    private VantagemConfig comum;
    private ClassePersonagem classe;
    private Raca raca;
    private ItemConfig item;
    private Long ficha;

    @BeforeEach
    void plantarSegredo() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        secreta = vantagens.save(VantagemConfig.builder().jogo(jogo).nome(SEGREDO).sigla(SIGLA)
                .tipoVantagem(TipoVantagem.INSOLITUS).formulaCusto("0").nivelMaximo(1).ordemExibicao(999).build());
        entityManager.persist(VantagemEfeito.builder().vantagemConfig(secreta).tipoEfeito(TipoEfeito.DADO_UP)
                .dadoNome("Dado secreto").dadoFaces("4,6").build());
        comum = vantagens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.VANTAGEM).findFirst().orElseThrow();
        entityManager.persist(VantagemPreRequisito.builder()
                .vantagem(comum).tipo(TipoPreRequisito.VANTAGEM).requisito(secreta).nivelMinimo(1).build());
        classe = classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        entityManager.persist(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).vantagemConfig(secreta).nivel(20).build());
        raca = racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        entityManager.persist(RacaVantagemPreDefinida.builder()
                .raca(raca).vantagemConfig(secreta).nivel(20).build());
        item = itens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        for (String alvo : List.of(SEGREDO, SIGLA)) {
            entityManager.persist(ItemRequisito.builder()
                    .itemConfig(item).tipo(TipoRequisito.VANTAGEM).alvo(alvo).valorMinimo(1).build());
        }
        sincronizar();
        ficha = ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Heroi\"}"))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    /** Todas as leituras de configuração, com cada id que possa levar ao segredo. */
    private List<String> varrer(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario) throws Exception {
        List<Long> ids = List.of(jogo.getId(), comum.getId(), secreta.getId(), classe.getId(), raca.getId(),
                item.getId());
        Pattern variavel = Pattern.compile("\\{[^}]+}");
        List<String> urls = new ArrayList<>();
        rotas.getHandlerMethods().keySet().stream()
                .filter(r -> r.getMethodsCondition().getMethods().contains(RequestMethod.GET))
                .flatMap(r -> r.getPatternValues().stream())
                .filter(p -> p.matches(".*(configuracoes|/config|regras|siglas|formulas).*"))
                .forEach(padrao -> {
                    String base = padrao.replace("{jogoId}", jogo.getId().toString());
                    if (!variavel.matcher(base).find()) {
                        urls.add(base);
                        return;
                    }
                    ids.forEach(id -> urls.add(variavel.matcher(base).replaceAll(id.toString())));
                });
        assertThat(urls).hasSizeGreaterThan(60);

        List<String> vazaram = new ArrayList<>();
        for (String url : urls) {
            MvcResult resposta = como(usuario, get(url + "?jogoId=" + jogo.getId())).andReturn();
            String corpo = resposta.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
            boolean citaId = resposta.getResponse().getStatus() == 200
                    && corpo.matches("(?s).*\"(vantagemConfigId|requisitoId|entityId)\":" + secreta.getId() + "\\b.*");
            if (corpo.contains(SEGREDO) || corpo.contains(SIGLA) || citaId) {
                vazaram.add(url);
            }
        }
        return vazaram;
    }

    private String corpo(org.springframework.test.web.servlet.ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private Long conceder() throws Exception {
        return ((Number) ler(como(mestre, post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", ficha, secreta.getId())),
                "$.id")).longValue();
    }

    private void naoConhece(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario) throws Exception {
        assertThat(varrer(usuario)).isEmpty();
        for (String caminho : List.of("/{id}", "/{id}/prerequisitos")) {
            como(usuario, get(VANTAGENS + caminho, secreta.getId())).andExpect(status().isNotFound());
        }
        como(usuario, get("/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos", jogo.getId(), secreta.getId()))
                .andExpect(status().isNotFound());
        como(usuario, get(VANTAGENS + "?jogoId={j}", jogo.getId()))
                .andExpect(jsonPath("$[?(@.id == " + secreta.getId() + ")]").isEmpty())
                .andExpect(jsonPath("$[?(@.id == " + comum.getId() + ")]").isNotEmpty());
    }

    @Test
    @DisplayName("Sem o Insólitus, nem nome nem sigla nem id em leitura alguma")
    void jogadorSemInsolitus() throws Exception {
        naoConhece(jogador);
    }

    @Test
    @DisplayName("Mestre de outro jogo que é jogador neste também não vê")
    void mestreDeOutroJogo() throws Exception {
        var outroMestre = criarUsuario("Outro Mestre", "MESTRE");
        criarJogo(outroMestre, "Outro " + java.util.UUID.randomUUID());
        participar(jogo, outroMestre, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        naoConhece(outroMestre);
    }

    @Test
    @DisplayName("Insólitus excluído, ainda apontado por classe, raça e pré-requisito, continua secreto")
    void excluidoContinuaSecreto() throws Exception {
        entityManager.createNativeQuery("update vantagem_config set deleted_at = current_timestamp where id = ?1")
                .setParameter(1, secreta.getId()).executeUpdate();
        sincronizar();

        assertThat(varrer(jogador)).isEmpty();
    }

    @Test
    @DisplayName("Mestre continua vendo tudo")
    void mestreVe() throws Exception {
        assertThat(varrer(mestre)).contains(VANTAGENS, VANTAGENS + "/" + secreta.getId(),
                "/api/jogos/" + jogo.getId() + "/siglas",
                "/api/v1/configuracoes/classes/" + classe.getId() + "/vantagens-predefinidas",
                "/api/v1/configuracoes/racas/" + raca.getId() + "/vantagens-predefinidas",
                "/api/v1/configuracoes/itens/" + item.getId() + "/requisitos");
    }

    @Test
    @DisplayName("Concedido, o dono vê nome e efeitos; revogado, deixa de ver")
    void concedidoERevogado() throws Exception {
        Long concedida = conceder();

        como(jogador, get(VANTAGENS + "/{id}", secreta.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value(SEGREDO))
                .andExpect(jsonPath("$.efeitos[0].dadoNome").value("Dado secreto"));
        como(jogador, get(VANTAGENS + "?jogoId={j}", jogo.getId()))
                .andExpect(jsonPath("$[?(@.id == " + secreta.getId() + ")]").isNotEmpty());
        como(jogador, get("/api/v1/configuracoes/itens/{i}/requisitos", item.getId()))
                .andExpect(jsonPath("$[?(@.alvo == '" + SIGLA + "')]").isNotEmpty());

        como(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", ficha, concedida)).andExpect(status().isNoContent());

        naoConhece(jogador);
    }

    @Test
    @DisplayName("Compra, motivos de vantagem e de item não dizem o nome")
    void mensagens() throws Exception {
        como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":" + secreta.getId() + "}"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(SEGREDO))));

        assertThat(corpo(como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))))
                .contains("Tem um requisito que só o Mestre conhece").doesNotContain(SEGREDO);
        assertThat(corpo(como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":" + comum.getId() + "}"))))
                .contains("Tem um requisito que só o Mestre conhece").doesNotContain(SEGREDO);

        como(mestre, post("/api/v1/fichas/{f}/itens", ficha).content("{\"itemConfigId\":" + item.getId()
                + ",\"quantidade\":1,\"forcarAdicao\":true}")).andExpect(status().isCreated());
        assertThat(corpo(como(jogador, get("/api/v1/fichas/{f}/itens", ficha)).andExpect(status().isOk())))
                .contains("Tem um requisito que só o Mestre conhece").doesNotContain(SEGREDO, SIGLA);
    }
}
