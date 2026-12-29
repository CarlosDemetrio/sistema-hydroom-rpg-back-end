package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Itens que só o Mestre dá ficam escondidos do jogador")
class ItensEscondidosIntegrationTest extends ContratoMvcTestBase {

    private static final String RARO = "Coroa Rara Que Ninguém Conhece";
    private static final String DADIVA = "Anel Do Segredo Que Ninguém Conhece";
    private static final String COMUM = "Colher Comum De Todos";
    private static final String ITENS = "/api/v1/configuracoes/itens";
    private static final String PACOTE = "/api/v1/jogos/{j}/pacote-regras";

    @Autowired private ItemConfigRepository itens;
    @Autowired private RaridadeItemConfigRepository raridades;
    @Autowired private TipoItemConfigRepository tipos;
    @Autowired private VantagemConfigRepository vantagens;
    @Autowired private ConfiguracaoClasseRepository classes;
    @Autowired private ConfiguracaoRacaRepository racas;
    @Autowired private KitConfigRepository kits;
    @Autowired private JogoRepository jogos;
    @Autowired private PacotesProntos prontos;

    private Usuario ana;
    private Usuario bia;
    private Long fichaDaAna;
    private Long fichaDaBia;
    private ItemConfig raro;
    private ItemConfig dadiva;
    private ItemConfig comum;

    @BeforeEach
    void plantar() throws Exception {
        ana = jogadorNoJogo("Ana");
        bia = jogadorNoJogo("Bia");
        raro = item(RARO, false);
        dadiva = item(DADIVA, true);
        comum = item(COMUM, true);
        VantagemConfig insolitus = vantagens.save(VantagemConfig.builder().jogo(jogo).nome("Dom Do Anel")
                .tipoVantagem(TipoVantagem.INSOLITUS).formulaCusto("0").nivelMaximo(1).ordemExibicao(900).build());
        entityManager.persist(ItemEfeito.builder().itemConfig(dadiva).tipoEfeito(TipoItemEfeito.DA_VANTAGEM)
                .dadiva(Dadiva.builder().vantagemAlvo(insolitus).build()).build());
        sincronizar();
        fichaDaAna = novaFicha(ana);
        fichaDaBia = novaFicha(bia);
        prontos.limpar();
    }

    @Test
    @DisplayName("Lista, total, detalhe, efeitos, requisitos e imagem não mostram o escondido; o Mestre vê tudo")
    void catalogoEscondido() throws Exception {
        int todos = total(mestre);
        assertThat(total(bia)).isLessThanOrEqualTo(todos - 2);
        assertThat(lista(bia)).contains(COMUM).doesNotContain(RARO, DADIVA);
        assertThat(lista(mestre)).contains(COMUM, RARO, DADIVA);

        for (Long escondido : List.of(raro.getId(), dadiva.getId())) {
            for (String rota : List.of("", "/efeitos", "/requisitos", "/imagem/arquivo")) {
                assertThat(status(bia, ITENS + "/" + escondido + rota)).as(rota).isEqualTo(404);
            }
            assertThat(status(mestre, ITENS + "/" + escondido)).isEqualTo(200);
        }
        assertThat(status(bia, ITENS + "/" + comum.getId())).isEqualTo(200);
    }

    @Test
    @DisplayName("Quem tem o item, ou o companheiro dele, o conhece; o outro jogador não")
    void quemTemConhece() throws Exception {
        dar(fichaDaAna, raro);
        entityManager.find(Ficha.class, fichaDaAna).setStatus(FichaStatus.ATIVA);
        sincronizar();
        Long companheiro = id(como(mestre, post("/api/v1/fichas/{f}/companheiros", fichaDaAna)
                .content("{\"nome\":\"Lobo\",\"tipo\":\"Animal\"}")));
        dar(companheiro, dadiva);

        assertThat(lista(ana)).contains(RARO, DADIVA);
        assertThat(status(ana, ITENS + "/" + raro.getId())).isEqualTo(200);
        assertThat(status(ana, ITENS + "/" + dadiva.getId() + "/efeitos")).isEqualTo(200);
        assertThat(lista(bia)).doesNotContain(RARO, DADIVA);
    }

    @Test
    @DisplayName("Equipamento inicial de classe ou raça aparece a todos")
    void equipamentoInicialAparece() throws Exception {
        entityManager.persist(ClasseEquipamentoInicial.builder()
                .classe(classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .itemConfig(itens.findById(raro.getId()).orElseThrow()).build());
        entityManager.persist(RacaEquipamentoInicial.builder()
                .raca(racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .itemConfig(itens.findById(dadiva.getId()).orElseThrow()).build());
        sincronizar();

        assertThat(lista(bia)).contains(RARO, DADIVA);
        assertThat(status(bia, ITENS + "/" + raro.getId())).isEqualTo(200);
        assertThat(pacote(bia)).contains(RARO, DADIVA);
    }

    @Test
    @DisplayName("Kit com peça escondida some da lista e responde 404 ao jogador")
    void kitComPecaEscondida() throws Exception {
        KitConfig kit = KitConfig.builder().jogo(jogo).nome("Kit Do Cofre").ordemExibicao(900).build();
        kit.getPecas().add(KitItem.builder().kit(kit).itemConfig(itens.findById(raro.getId()).orElseThrow())
                .quantidade(1).ordem(1).build());
        Long kitId = kits.save(kit).getId();
        sincronizar();

        assertThat(corpo(bia, "/api/v1/configuracoes/kits?jogoId=" + jogo.getId()))
                .doesNotContain("Kit Do Cofre", RARO);
        assertThat(status(bia, "/api/v1/configuracoes/kits/" + kitId)).isEqualTo(404);
        assertThat(status(mestre, "/api/v1/configuracoes/kits/" + kitId)).isEqualTo(200);

        dar(fichaDaAna, raro);
        assertThat(status(ana, "/api/v1/configuracoes/kits/" + kitId)).isEqualTo(200);
    }

    @Test
    @DisplayName("Pegar item ou kit escondido responde igual ao que não existe; o Mestre entrega")
    void pegarEscondido() throws Exception {
        KitConfig kit = KitConfig.builder().jogo(jogo).nome("Kit Do Cofre").ordemExibicao(900).build();
        kit.getPecas().add(KitItem.builder().kit(kit).itemConfig(itens.findById(raro.getId()).orElseThrow())
                .quantidade(1).ordem(1).build());
        Long kitId = kits.save(kit).getId();
        sincronizar();

        for (Long id : List.of(raro.getId(), dadiva.getId())) {
            assertThat(pegar(bia, "", "itemConfigId", id)).isEqualTo(pegar(bia, "", "itemConfigId", 987654321L));
        }
        assertThat(pegar(bia, "/kit", "kitId", kitId)).isEqualTo(pegar(bia, "/kit", "kitId", 987654321L));
        assertThat(resposta(mestre, post("/api/v1/fichas/{f}/itens/kit", fichaDaBia)
                .content("{\"kitId\":" + kitId + "}")).status()).isEqualTo(201);
    }

    /** Situação e mensagem, sem o número pedido. */
    private String pegar(Usuario quem, String rota, String campo, Long id) throws Exception {
        Resposta r = resposta(quem, post("/api/v1/fichas/" + fichaDaBia + "/itens" + rota)
                .content("{\"" + campo + "\":" + id + ",\"quantidade\":1}"));
        assertThat(r.status()).isEqualTo(404);
        String mensagem = com.jayway.jsonpath.JsonPath.read(r.corpo(), "$.message");
        return mensagem.replace(id.toString(), "N");
    }

    @Test
    @DisplayName("Pacote com a cópia quente: cada jogador recebe só o seu, e receber ou perder muda a resposta")
    void pacoteComCopiaQuente() throws Exception {
        Long linha = dar(fichaDaAna, raro);

        var daAna = resposta(ana, get(PACOTE, jogo.getId()));
        var daBia = resposta(bia, get(PACOTE, jogo.getId()));
        assertThat(daAna.corpo()).contains(RARO, COMUM).doesNotContain(DADIVA);
        assertThat(daBia.corpo()).contains(COMUM).doesNotContain(RARO, DADIVA);
        assertThat(daAna.selo()).isNotEqualTo(daBia.selo());
        assertThat(pacote(ana)).isEqualTo(daAna.corpo());
        assertThat(pacote(mestre)).contains(RARO, DADIVA);

        como(mestre, delete("/api/v1/fichas/{f}/itens/{i}", fichaDaAna, linha)).andReturn();
        sincronizar();
        var semNada = resposta(ana, get(PACOTE, jogo.getId()).param("selo", daAna.selo()));
        assertThat(semNada.status()).isEqualTo(200);
        assertThat(semNada.corpo()).doesNotContain(RARO);
        assertThat(semNada.selo()).isEqualTo(daBia.selo());

        dar(fichaDaBia, raro);
        assertThat(pacote(bia)).contains(RARO);
        assertThat(pacote(ana)).doesNotContain(RARO);
    }

    @Test
    @DisplayName("Com a regra ligada o jogador vê tudo, como antes; desligada, volta a esconder")
    void mestreLigaEDesliga() throws Exception {
        assertThat(pacote(bia)).doesNotContain(RARO, DADIVA);

        regra(true);
        assertThat(lista(bia)).contains(COMUM, RARO, DADIVA);
        assertThat(total(bia)).isEqualTo(total(mestre));
        assertThat(status(bia, ITENS + "/" + raro.getId())).isEqualTo(200);
        assertThat(pacote(bia)).contains(RARO, DADIVA);

        regra(false);
        assertThat(lista(bia)).doesNotContain(RARO, DADIVA);
        assertThat(pacote(bia)).doesNotContain(RARO, DADIVA);
    }

    private void regra(boolean ve) throws Exception {
        assertThat(resposta(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"jogadorVeItensDoMestre\":" + ve + "}")).status()).isEqualTo(200);
        sincronizar();
        // a versão das regras só soma no commit, e este teste não faz commit
        jogos.somarVersaoRegras(jogo.getId());
        sincronizar();
    }

    private record Resposta(int status, String corpo, String selo) {}

    private Resposta resposta(Usuario quem,
                              org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder pedido)
            throws Exception {
        var http = como(quem, pedido).andReturn().getResponse();
        return new Resposta(http.getStatus(), http.getContentAsString(StandardCharsets.UTF_8),
                http.getHeader("X-Selo"));
    }

    private String corpo(Usuario quem, String url) throws Exception {
        Resposta r = resposta(quem, get(url));
        assertThat(r.status()).isEqualTo(200);
        return r.corpo();
    }

    private int status(Usuario quem, String url) throws Exception {
        return resposta(quem, get(url)).status();
    }

    private String pacote(Usuario quem) throws Exception {
        Resposta r = resposta(quem, get(PACOTE, jogo.getId()));
        assertThat(r.status()).isEqualTo(200);
        return r.corpo();
    }

    private String lista(Usuario quem) throws Exception {
        return corpo(quem, ITENS + "?size=2000&jogoId=" + jogo.getId());
    }

    private int total(Usuario quem) throws Exception {
        return com.jayway.jsonpath.JsonPath.read(corpo(quem, ITENS + "?size=1&jogoId=" + jogo.getId()),
                "$.totalElements");
    }

    private Long id(org.springframework.test.web.servlet.ResultActions acao) throws Exception {
        return ((Number) ler(acao, "$.id")).longValue();
    }

    private Long dar(Long ficha, ItemConfig item) throws Exception {
        Long linha = id(como(mestre, post("/api/v1/fichas/{f}/itens", ficha)
                .content("{\"itemConfigId\":" + item.getId() + "}")));
        sincronizar();
        return linha;
    }

    private Long novaFicha(Usuario dono) throws Exception {
        return id(como(dono, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Heroi\"}")));
    }

    private Usuario jogadorNoJogo(String nome) {
        Usuario usuario = criarUsuario(nome, "JOGADOR");
        participar(jogo, usuario, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        return usuario;
    }

    private ItemConfig item(String nome, boolean raridadeAberta) {
        return itens.save(ItemConfig.builder().jogo(jogo).nome(nome)
                .raridade(raridades.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                        .filter(r -> r.isPodeJogadorAdicionar() == raridadeAberta).findFirst().orElseThrow())
                .tipo(tipos.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .peso(BigDecimal.ONE).nivelMinimo(1).ordemExibicao(900).build());
    }
}
