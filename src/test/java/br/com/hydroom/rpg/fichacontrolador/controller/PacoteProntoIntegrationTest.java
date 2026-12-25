package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.controller.configuracao.ImagemDeCadastroController;
import br.com.hydroom.rpg.fichacontrolador.filter.RefreshAuthoritiesFilter;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import org.springframework.web.context.WebApplicationContext;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Pacote pronto: selo, cabeçalhos, memória e o segredo de cada um")
class PacoteProntoIntegrationTest extends ContratoMvcTestBase {

    private static final String URL = "/api/v1/jogos/{jogoId}/pacote-regras";
    private static final String X = "Segredo Do Xis Que Ninguém Conhece";
    private static final String Y = "Segredo Do Ipsilon Que Ninguém Conhece";
    private static final String DIFICULDADE = "Dificuldade Só Do Mestre";
    private static final String DO_SPRING = "no-cache, no-store, max-age=0, must-revalidate";
    private static final String DA_IMAGEM = "max-age=31536000, private, immutable";

    @Autowired private VantagemConfigRepository vantagens;
    @Autowired private VantagemPreRequisitoRepository preRequisitos;
    @Autowired private ConfiguracaoClasseRepository classes;
    @Autowired private ConfiguracaoRacaRepository racas;
    @Autowired private ClasseVantagemPreDefinidaRepository classeVantagens;
    @Autowired private NpcDificuldadeConfigRepository dificuldades;
    @Autowired private FichaRepository fichas;
    @Autowired private PacotesProntos prontos;
    @Autowired private WebApplicationContext contexto;
    @Autowired private RefreshAuthoritiesFilter filtroDaConta;
    @Autowired private PacoteRegrasController pacotes;
    @Autowired private ImagemDeCadastroController imagens;
    @MockitoBean private ArmazenamentoImagens armazenamento;

    private VantagemConfig xis;
    private VantagemConfig ipsilon;
    private ClassePersonagem classe;
    private Raca raca;
    private Usuario ana;
    private Usuario bia;
    private Usuario caio;
    private Long fichaDaAna;
    private Long fichaDaBia;
    private Long fichaDoCaio;

    @BeforeEach
    void plantarSegredos() throws Exception {
        ana = jogadorNoJogo("Ana");
        bia = jogadorNoJogo("Bia");
        caio = jogadorNoJogo("Caio");
        xis = insolitus(X, 998);
        ipsilon = insolitus(Y, 999);
        classe = classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        raca = racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        VantagemConfig comum = vantagens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        for (VantagemConfig segredo : List.of(xis, ipsilon)) {
            preRequisitos.save(VantagemPreRequisito.builder().vantagem(comum)
                    .tipo(TipoPreRequisito.VANTAGEM).requisito(segredo).nivelMinimo(1).build());
            classeVantagens.save(ClasseVantagemPreDefinida.builder()
                    .classePersonagem(classe).vantagemConfig(segredo).nivel(20).build());
        }
        dificuldades.save(NpcDificuldadeConfig.builder().jogo(jogo).nome(DIFICULDADE).foco(FocoNpc.FISICO)
                .ordemExibicao(900).build());
        sincronizar();
        fichaDaAna = novaFicha(ana);
        fichaDaBia = novaFicha(bia);
        fichaDoCaio = novaFicha(caio);
        conceder(fichaDaAna, xis);
        conceder(fichaDoCaio, ipsilon);
        prontos.limpar();
        when(armazenamento.abrir(anyString()))
                .thenAnswer(c -> Optional.of(new ArmazenamentoImagens.Aberto(
                        new ByteArrayInputStream(new byte[]{1, 2, 3}), 3)));
    }

    @AfterEach
    void religar() {
        camada("cloudflare", true);
        camada("aparelho", true);
        ReflectionTestUtils.setField(AopTestUtils.<Object>getTargetObject(imagens), "cloudflare", true);
    }

    private void camada(String nome, boolean ligada) {
        ReflectionTestUtils.setField(AopTestUtils.<Object>getTargetObject(pacotes), nome, ligada);
    }

    private Usuario jogadorNoJogo(String nome) {
        Usuario usuario = criarUsuario(nome, "JOGADOR");
        participar(jogo, usuario, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        return usuario;
    }

    private VantagemConfig insolitus(String nome, int ordem) {
        return vantagens.save(VantagemConfig.builder().jogo(jogo).nome(nome).tipoVantagem(TipoVantagem.INSOLITUS)
                .formulaCusto("0").nivelMaximo(1).ordemExibicao(ordem).build());
    }

    private Long novaFicha(Usuario dono) throws Exception {
        return ((Number) ler(como(dono, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Heroi\"}")), "$.id")).longValue();
    }

    private Long conceder(Long ficha, VantagemConfig vantagem) throws Exception {
        return ((Number) ler(como(mestre,
                post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", ficha, vantagem.getId())), "$.id")).longValue();
    }

    private record Resposta(int status, String corpo, String selo, String copia, MockHttpServletResponse http) {
    }

    private Resposta resposta(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        var http = como(quem, pedido).andReturn().getResponse();
        return new Resposta(http.getStatus(), http.getContentAsString(StandardCharsets.UTF_8),
                http.getHeader("X-Selo"), http.getHeader("X-Copia"), http);
    }

    private Resposta pacote(Usuario quem) throws Exception {
        return resposta(quem, get(URL, jogo.getId()));
    }

    private void conferir(Resposta resposta, VantagemConfig... ve) {
        List<Long> esperados = List.of(ve).stream().map(VantagemConfig::getId).toList();
        for (VantagemConfig segredo : List.of(xis, ipsilon)) {
            boolean visto = esperados.contains(segredo.getId());
            assertThat(resposta.corpo().contains(segredo.getNome())).as(segredo.getNome()).isEqualTo(visto);
            assertThat(resposta.corpo().matches("(?s).*\"(vantagemConfigId|requisitoId|id)\":" + segredo.getId()
                    + ",\"(jogoId|nome)\".*")).as("id " + segredo.getNome()).isEqualTo(visto);
        }
        assertThat(resposta.corpo()).doesNotContain(DIFICULDADE);
    }

    private static List<List<Usuario>> ordens(List<Usuario> pessoas) {
        if (pessoas.size() < 2) {
            return List.of(pessoas);
        }
        List<List<Usuario>> ordens = new ArrayList<>();
        for (Usuario primeira : pessoas) {
            List<Usuario> resto = new ArrayList<>(pessoas);
            resto.remove(primeira);
            for (List<Usuario> ordem : ordens(resto)) {
                List<Usuario> completa = new ArrayList<>(List.of(primeira));
                completa.addAll(ordem);
                ordens.add(completa);
            }
        }
        return ordens;
    }

    @Test
    @DisplayName("Em qualquer ordem, com a memória quente, cada um recebe só o que é dele")
    void cadaUmOSeu() throws Exception {
        Map<Long, VantagemConfig[]> ve = Map.of(
                ana.getId(), new VantagemConfig[]{xis},
                bia.getId(), new VantagemConfig[]{},
                caio.getId(), new VantagemConfig[]{ipsilon});
        for (List<Usuario> ordem : ordens(List.of(mestre, ana, bia, caio))) {
            prontos.limpar();
            for (int volta = 0; volta < 2; volta++) {
                for (Usuario quem : ordem) {
                    Resposta r = pacote(quem);
                    assertThat(r.status()).isEqualTo(200);
                    if (quem == mestre) {
                        assertThat(r.corpo()).contains(X, Y);
                        assertThat(r.selo()).startsWith("MESTRE-");
                        assertThat(r.copia()).isEqualTo("guardar");
                        continue;
                    }
                    conferir(r, ve.get(quem.getId()));
                    boolean semSegredo = quem == bia;
                    assertThat(r.selo()).startsWith(semSegredo ? "JOGADOR-" : "PESSOAL-");
                    assertThat(r.copia()).isEqualTo(semSegredo ? "guardar" : null);
                }
            }
        }
    }

    @Test
    @DisplayName("O selo ou a cópia de outro não serve: recebe o próprio")
    void seloDeOutro() throws Exception {
        for (Usuario outro : List.of(mestre, ana, caio)) {
            String selo = pacote(outro).selo();
            Resposta r = resposta(bia, get(URL, jogo.getId()).param("selo", selo).header("X-Copias", selo));

            assertThat(r.status()).isEqualTo(200);
            assertThat(r.copia()).isEqualTo("guardar");
            conferir(r);
        }
        String daBia = pacote(bia).selo();
        Resposta r = resposta(ana, get(URL, jogo.getId()).param("selo", daBia).header("X-Copias", daBia));
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.copia()).isNull();
        conferir(r, xis);
    }

    @Test
    @DisplayName("Selo certo dá 204; cópia na borda dá 204 usar, nunca para quem tem segredo")
    void seloECopia() throws Exception {
        for (Usuario quem : List.of(mestre, bia)) {
            String selo = pacote(quem).selo();
            Resposta doAparelho = resposta(quem, get(URL, jogo.getId()).param("selo", selo));
            assertThat(doAparelho.status()).isEqualTo(204);
            assertThat(doAparelho.selo()).isEqualTo(selo);
            assertThat(doAparelho.copia()).isNull();

            Resposta daBorda = resposta(quem, get(URL, jogo.getId()).header("X-Copias", "outra, " + selo));
            assertThat(daBorda.status()).isEqualTo(204);
            assertThat(daBorda.copia()).isEqualTo("usar");
            assertThat(daBorda.selo()).isEqualTo(selo);
        }
        String daAna = pacote(ana).selo();
        Resposta semBorda = resposta(ana, get(URL, jogo.getId()).header("X-Copias", daAna));
        assertThat(semBorda.status()).isEqualTo(200);
        assertThat(semBorda.copia()).isNull();
        assertThat(resposta(ana, get(URL, jogo.getId()).param("selo", daAna)).status()).isEqualTo(204);
    }

    @Test
    @DisplayName("Tela antiga: versão conhecida dá 204 só para quem não tem segredo")
    void conhecida() throws Exception {
        String versao = String.valueOf((Object) ler(como(mestre, get(URL, jogo.getId())), "$.versao"));
        for (Usuario quem : List.of(mestre, bia)) {
            Resposta r = resposta(quem, get(URL, jogo.getId()).param("conhecida", versao));
            assertThat(r.status()).isEqualTo(204);
            assertThat(r.selo()).isNotNull();
        }
        Resposta daAna = resposta(ana, get(URL, jogo.getId()).param("conhecida", versao));
        assertThat(daAna.status()).isEqualTo(200);
        conferir(daAna, xis);
    }

    private void mudouPara(Usuario quem, String seloVelho, Object versao, VantagemConfig... ve) throws Exception {
        Resposta r = resposta(quem, get(URL, jogo.getId()).param("selo", seloVelho));
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.selo()).isNotEqualTo(seloVelho);
        conferir(r, ve);
        assertThat((Object) com.jayway.jsonpath.JsonPath.read(r.corpo(), "$.versao")).isEqualTo(versao);
    }

    @Test
    @DisplayName("Conceder e revogar valem no pedido seguinte, sem mudar a versão")
    void concederERevogar() throws Exception {
        Resposta antes = pacote(bia);
        Object versao = com.jayway.jsonpath.JsonPath.read(antes.corpo(), "$.versao");

        Long concedida = conceder(fichaDaBia, xis);
        mudouPara(bia, antes.selo(), versao, xis);
        String comXis = pacote(bia).selo();

        como(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", fichaDaBia, concedida));
        mudouPara(bia, comXis, versao);
    }

    @Test
    @DisplayName("Concessão automática por nível, ficha excluída e ficha entregue a outro também")
    void outrosCaminhos() throws Exception {
        classeVantagens.save(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).vantagemConfig(xis).nivel(1).build());
        sincronizar();
        String antes = pacote(bia).selo();
        conferir(pacote(bia));

        como(mestre, put("/api/v1/fichas/{f}", fichaDaBia).content("{\"classeId\":" + classe.getId() + "}"));
        Resposta automatica = resposta(bia, get(URL, jogo.getId()).param("selo", antes));
        assertThat(automatica.status()).isEqualTo(200);
        conferir(automatica, xis);

        Ficha daBia = fichas.findById(fichaDaBia).orElseThrow();
        daBia.setJogadorId(caio.getId());
        fichas.save(daBia);
        sincronizar();
        conferir(pacote(bia));
        conferir(pacote(caio), xis, ipsilon);

        Ficha doCaio = fichas.findById(fichaDoCaio).orElseThrow();
        doCaio.delete();
        fichas.save(doCaio);
        sincronizar();
        conferir(pacote(caio), xis);
    }

    @Test
    @DisplayName("Insólitus recebido em outro jogo não muda o pacote deste")
    void fichaEmOutroJogo() throws Exception {
        String antes = pacote(bia).selo();
        Jogo outro = criarJogo(mestre, "Outro jogo de " + bia.getId());
        participar(outro, bia, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        VantagemConfig alheio = vantagens.save(VantagemConfig.builder().jogo(outro).nome("Alheio")
                .tipoVantagem(TipoVantagem.INSOLITUS).formulaCusto("0").nivelMaximo(1).ordemExibicao(999).build());
        sincronizar();
        Long ficha = ((Number) ler(como(bia, post("/api/v1/jogos/{j}/fichas", outro.getId())
                .content("{\"jogoId\":" + outro.getId() + ",\"nome\":\"Outra\"}")), "$.id")).longValue();
        conceder(ficha, alheio);

        assertThat(resposta(bia, get(URL, jogo.getId()).param("selo", antes)).status()).isEqualTo(204);
    }

    private Long comImagem() {
        Raca comImagem = racas.findById(raca.getId()).orElseThrow();
        comImagem.setImagem(new ImagemDoCadastro("cadastros/raca.png", null));
        racas.save(comImagem);
        sincronizar();
        return comImagem.getId();
    }

    @Test
    @DisplayName("Quem está fora, saiu ou foi bloqueado não recebe nada, mesmo com selo e cópia certos")
    void semPermissao() throws Exception {
        String selo = pacote(bia).selo();
        Long comImagem = comImagem();
        String daImagem = resposta(bia, get("/api/v1/configuracoes/racas/{id}/imagem/arquivo", comImagem)).selo();

        Usuario fora = criarUsuario("Fora", "JOGADOR");
        Usuario pendente = criarUsuario("Pendente", "JOGADOR");
        participar(jogo, pendente, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        Usuario banido = criarUsuario("Banido", "JOGADOR");
        participar(jogo, banido, RoleJogo.JOGADOR, StatusParticipante.BANIDO);
        Usuario removido = criarUsuario("Removido", "JOGADOR");
        JogoParticipante saiu = participar(jogo, removido, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        JogoParticipante carregado = participanteRepository.findById(saiu.getId()).orElseThrow();
        carregado.delete();
        participanteRepository.save(carregado);
        sincronizar();

        for (Usuario quem : List.of(fora, pendente, banido, removido)) {
            for (var pedido : List.of(
                    get(URL, jogo.getId()).param("selo", selo).header("X-Copias", selo),
                    get(URL + "?conhecida=0", jogo.getId()).header("X-Copias", selo),
                    get("/api/v1/configuracoes/racas/{id}/imagem/arquivo", comImagem)
                            .header("X-Copias", daImagem))) {
                Resposta r = resposta(quem, pedido);
                assertThat(r.status()).as(quem.getNome()).isEqualTo(403);
                assertThat(r.selo()).isNull();
                assertThat(r.copia()).isNull();
                assertThat(r.corpo()).doesNotContain(X, Y);
                assertThat(r.http().getHeader("Cache-Control")).isEqualTo(DO_SPRING);
            }
        }

        Usuario conta = usuarioRepository.findById(bia.getId()).orElseThrow();
        conta.setStatus(UsuarioStatus.BANIDO);
        usuarioRepository.save(conta);
        sincronizar();
        var principal = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_JOGADOR")),
                Map.of("email", bia.getEmail()), "email");
        // O bloqueio da conta é do filtro, que o MockMvc base não põe
        var bloqueada = MockMvcBuilders.webAppContextSetup(contexto)
                .apply(springSecurity()).addFilters(filtroDaConta).build().perform(get(URL, jogo.getId()).param("selo", selo).header("X-Copias", selo)
                        .with(authentication(new OAuth2AuthenticationToken(principal, principal.getAuthorities(),
                                "google"))))
                .andReturn().getResponse();
        assertThat(bloqueada.getStatus()).isEqualTo(401);
        assertThat(bloqueada.getHeader("X-Selo")).isNull();
    }

    @Test
    @DisplayName("Memória esvaziada: mesmo selo. Conteúdo trocado com a mesma versão: selo novo")
    void memoriaEsvaziada() throws Exception {
        String selo = pacote(bia).selo();
        prontos.limpar();
        assertThat(resposta(bia, get(URL, jogo.getId()).param("selo", selo)).status()).isEqualTo(204);

        entityManager.createNativeQuery("update racas set descricao = 'trocada por fora' where id = ?1")
                .setParameter(1, raca.getId()).executeUpdate();
        prontos.limpar();
        Resposta r = resposta(bia, get(URL, jogo.getId()).param("selo", selo));
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.selo()).isNotEqualTo(selo);
    }

    @Test
    @DisplayName("Cabeçalhos do pacote, das outras leituras e dos erros são os do Spring")
    void cabecalhosDoSpring() throws Exception {
        String selo = pacote(bia).selo();
        Usuario fora = criarUsuario("Fora", "JOGADOR");
        List<Resposta> respostas = List.of(
                pacote(bia),
                resposta(bia, get(URL, jogo.getId()).param("selo", selo)),
                resposta(bia, get(URL, jogo.getId()).header("X-Copias", selo)),
                resposta(bia, get(URL, jogo.getId()).param("conhecida", "abc")),
                resposta(fora, get(URL, jogo.getId())),
                resposta(mestre, get("/api/v1/configuracoes/generos/{id}", 999_999L)),
                resposta(bia, get("/api/v1/usuarios/me")),
                resposta(bia, get("/api/v1/fichas/{f}", fichaDaBia)),
                resposta(bia, get("/api/v1/configuracoes/generos?jogoId={j}", jogo.getId())),
                resposta(mestre, post("/api/v1/configuracoes/generos")
                        .content("{\"jogoId\":%d,\"nome\":\"Genero Novo\"}".formatted(jogo.getId()))),
                resposta(bia, get("/api/public/health")),
                resposta(bia, get("/oauth2/authorization/google")));
        assertThat(respostas).extracting(Resposta::status)
                .containsExactly(200, 204, 204, 400, 403, 404, 200, 200, 200, 201, 200, 302);
        for (Resposta r : respostas) {
            assertThat(r.http().getHeader("Cache-Control")).isEqualTo(DO_SPRING);
            assertThat(r.http().getHeader("Pragma")).isEqualTo("no-cache");
            assertThat(r.http().getHeader("Expires")).isEqualTo("0");
            assertThat(r.http().getHeaders("Vary"))
                    .contains("Origin", "Access-Control-Request-Method", "Access-Control-Request-Headers");
        }
        assertThat(respostas.getFirst().http().getContentType()).isEqualTo("application/json");
    }

    @Test
    @DisplayName("Imagem de cadastro: 200 e 204 guardam um ano; com a cópia, o arquivo não é aberto")
    void imagemDeCadastro() throws Exception {
        String url = "/api/v1/configuracoes/racas/{id}/imagem/arquivo";
        Long comImagem = comImagem();

        Resposta cheia = resposta(bia, get(url, comImagem).header("X-Copias", "outra"));
        assertThat(cheia.status()).isEqualTo(200);
        assertThat(cheia.selo()).matches("[0-9a-f]{16}").isEqualTo(PacotesProntos.resumo("cadastros/raca.png"));
        assertThat(cheia.copia()).isEqualTo("guardar");
        assertThat(cheia.http().getHeader("Cache-Control")).isEqualTo(DA_IMAGEM);

        clearInvocations(armazenamento);
        Resposta daBorda = resposta(bia, get(url, comImagem).header("X-Copias", "a," + cheia.selo()));
        assertThat(daBorda.status()).isEqualTo(204);
        assertThat(daBorda.copia()).isEqualTo("usar");
        assertThat(daBorda.http().getHeader("Cache-Control")).isEqualTo(DA_IMAGEM);
        verify(armazenamento, never()).abrir(any());

        ReflectionTestUtils.setField(AopTestUtils.<Object>getTargetObject(imagens), "cloudflare", false);
        Resposta semBorda = resposta(bia, get(url, comImagem).header("X-Copias", cheia.selo()));
        assertThat(semBorda.status()).isEqualTo(200);
        assertThat(semBorda.copia()).isNull();

        Resposta semImagem = resposta(bia, get("/api/v1/configuracoes/racas/{id}/imagem/arquivo", 999_999L));
        assertThat(semImagem.status()).isEqualTo(404);
        assertThat(semImagem.http().getHeader("Cache-Control")).isEqualTo(DO_SPRING);
    }

    @Test
    @DisplayName("O canal de eventos não é guardado")
    void eventosSemGuardar() throws Exception {
        var resposta = como(bia, get("/api/v1/eventos")).andReturn().getResponse();
        assertThat(resposta.getHeader("Cache-Control")).isEqualTo("no-store");
    }

    private final JsonMapper json = JsonMapper.builder().build();

    private JsonNode rota(Usuario quem, String url, Object... ids) throws Exception {
        Resposta r = resposta(quem, get(url, ids));
        assertThat(r.status()).as(url).isEqualTo(200);
        return json.readTree(r.corpo());
    }

    private JsonNode todosOsItens(Usuario quem) throws Exception {
        ArrayNode itens = json.createArrayNode();
        for (int pagina = 0; ; pagina++) {
            JsonNode lida = rota(quem, "/api/v1/configuracoes/itens?jogoId={j}&page={p}&size=7",
                    jogo.getId(), pagina);
            lida.get("content").forEach(itens::add);
            if (lida.get("content").size() < 7) {
                return itens;
            }
        }
    }

    private List<Long> idsDe(JsonNode lista) {
        List<Long> ids = new ArrayList<>();
        lista.forEach(i -> ids.add(i.get("id").asLong()));
        return ids;
    }

    private void montarKits() throws Exception {
        List<Long> itens = idsDe(todosOsItens(mestre));
        Long moeda = idsDe(rota(mestre, "/api/v1/configuracoes/moedas?jogoId={j}", jogo.getId())).getLast();
        for (String dono : List.of("classes/" + classe.getId(), "racas/" + raca.getId())) {
            // O opcional entra antes do obrigatório: a ordem de saída não é a de cadastro
            for (int i = 1; i >= 0; i--) {
                assertThat(resposta(mestre, post("/api/v1/configuracoes/" + dono + "/equipamentos-iniciais")
                        .content("{\"itemConfigId\":%d,\"obrigatorio\":%s%s}".formatted(itens.get(i), i == 0,
                                i == 0 ? "" : ",\"grupoEscolha\":1")))
                        .status()).isEqualTo(201);
            }
            assertThat(resposta(mestre, put("/api/v1/configuracoes/" + dono + "/dinheiro-inicial")
                    .content("{\"itens\":[{\"moedaId\":%d,\"quantidade\":3}]}".formatted(moeda))).status())
                    .isEqualTo(200);
        }
        // Item excluído por fora, ainda citado no kit: a rota o mostra, o pacote também
        entityManager.createNativeQuery("update item_configs set deleted_at = current_timestamp where id = ?1")
                .setParameter(1, itens.get(1)).executeUpdate();
        prontos.limpar();
    }

    @Test
    @DisplayName("Cada lista nova do pacote é o JSON da rota dela, para o Mestre e para o Jogador")
    void igualAsRotas() throws Exception {
        montarKits();
        String config = "/api/v1/configuracoes/";
        for (Usuario quem : List.of(mestre, bia)) {
            JsonNode p = rota(quem, URL, jogo.getId());
            assertThat(p.get("itens")).isNotEmpty().isEqualTo(todosOsItens(quem));
            for (var lista : Map.of("raridadesItem", "raridades-item", "tiposItem", "tipos-item",
                    "moedas", "moedas", "condicoes", "condicoes").entrySet()) {
                assertThat(p.get(lista.getKey())).as(lista.getKey()).isNotEmpty()
                        .isEqualTo(rota(quem, config + lista.getValue() + "?jogoId={j}", jogo.getId()));
            }
            if (quem == mestre) {
                assertThat(p.get("npcDificuldades")).isNotEmpty()
                        .isEqualTo(rota(quem, config + "npc-dificuldades?jogoId={j}", jogo.getId()));
            } else {
                assertThat(p.get("npcDificuldades").isNull()).isTrue();
            }
            for (String[] dono : new String[][]{{"classes", "classe", "classes"}, {"racas", "raca", "racas"}}) {
                ArrayNode kits = json.createArrayNode();
                ObjectNode dinheiro = json.createObjectNode();
                for (Long id : idsDe(p.get(dono[2]))) {
                    String base = config + dono[0] + "/" + id;
                    rota(quem, base + "/equipamentos-iniciais").forEach(kits::add);
                    dinheiro.set(String.valueOf(id), rota(quem, base + "/dinheiro-inicial"));
                }
                assertThat(p.get(dono[1] + "Equipamentos")).isNotEmpty().isEqualTo(kits);
                assertThat(p.get(dono[1] + "Dinheiro")).isEqualTo(dinheiro);
            }
            assertThat(p.get("regras")).isEqualTo(rota(quem, "/api/v1/jogos/{j}/regras", jogo.getId()));
            assertThat(p.get("faixasCarga"))
                    .isEqualTo(rota(quem, "/api/v1/jogos/{j}/regras/faixas-carga", jogo.getId()));
        }
    }

    @Test
    @DisplayName("Borda desligada: ignora X-Copias e não manda X-Copia")
    void semBorda() throws Exception {
        String selo = pacote(bia).selo();
        camada("cloudflare", false);

        Resposta r = resposta(bia, get(URL, jogo.getId()).header("X-Copias", selo));
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.copia()).isNull();
    }

    @Test
    @DisplayName("Aparelho desligado: nunca 204 a selo ou versão, e avisa para não guardar")
    void semAparelho() throws Exception {
        Resposta antes = pacote(bia);
        camada("aparelho", false);

        for (var pedido : List.of(get(URL, jogo.getId()).param("selo", antes.selo()),
                get(URL, jogo.getId()).param("conhecida", "0"), get(URL, jogo.getId()))) {
            Resposta r = resposta(bia, pedido);
            assertThat(r.status()).isEqualTo(200);
            assertThat(r.http().getHeader("X-Aparelho")).isEqualTo("nao-guardar");
        }
    }
}
