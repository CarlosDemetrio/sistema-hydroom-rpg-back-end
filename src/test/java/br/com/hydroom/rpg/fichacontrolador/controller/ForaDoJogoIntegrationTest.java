package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.nio.charset.StandardCharsets;
import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * BE-25: quem foi banido, removido, rejeitado ou voltou a ser pendente não lê nem grava a própria
 * ficha. Os endpoints vêm do Spring, não de uma lista: um novo sem a regra quebra este teste.
 */
@DisplayName("Quem saiu do jogo não mexe mais na ficha")
class ForaDoJogoIntegrationTest extends ContratoMvcTestBase {

    private static final String FORA = "Você não participa mais deste jogo.";
    private static final Pattern VARIAVEL = Pattern.compile("([^/{}]+)/\\{([^}]+)}");

    /** Leituras que um NPC revelado libera ao jogador. */
    private static final Set<String> LEITURAS_DE_NPC = Set.of(
            "GET /api/v1/fichas/{id}", "GET /api/v1/fichas/{fichaId}/imagens");

    /** Se a regra falhar, o teste acusa sem tentar enviar imagem para fora. */
    @MockitoBean private ArmazenamentoImagens armazenamento;
    @Autowired private JdbcTemplate jdbc;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping rotas;

    private JogoParticipante participacao;
    private Long fichaId;
    private Long npcId;
    private Map<String, Long> daFicha;
    private Map<String, Long> doNpc;
    private Map<String, String> corpos;

    enum Situacao { BANIDO, REMOVIDO, PENDENTE, REJEITADO }

    private record Rota(String metodo, String caminho, boolean soMestre, boolean temCorpo) {
        String nome() {
            return metodo + " " + caminho;
        }
    }

    @BeforeEach
    void montarFichas() throws Exception {
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(new byte[]{1}), 1)));
        participacao = participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        fichaId = ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated()), "$.id")).longValue();
        npcId = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Vilão\",\"visivelGlobalmente\":true}".formatted(jogo.getId()), jogo.getId());
        como(mestre, post("/api/v1/fichas/{id}/visibilidade", npcId)
                .content("{\"jogadoresIds\":[%d]}".formatted(jogador.getId()))).andExpect(status().isOk());

        List<Long> vantagens = ids("SELECT v FROM VantagemConfig v WHERE v.jogo.id = :jogo AND v.tipoVantagem = "
                + "br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem.VANTAGEM ORDER BY v.id",
                VantagemConfig.class, VantagemConfig::getId);
        List<Long> dados = ids("SELECT d FROM DadoProspeccaoConfig d WHERE d.jogo.id = :jogo ORDER BY d.id",
                DadoProspeccaoConfig.class, DadoProspeccaoConfig::getId);
        Long atributo = ids("SELECT a FROM AtributoConfig a WHERE a.jogo.id = :jogo ORDER BY a.id",
                AtributoConfig.class, AtributoConfig::getId).getFirst();
        Long aptidao = ids("SELECT a FROM AptidaoConfig a WHERE a.jogo.id = :jogo ORDER BY a.id",
                AptidaoConfig.class, AptidaoConfig::getId).getFirst();

        // Uma vantagem que a ficha já tem: comprá-la de novo também diz que saiu do jogo, não "já possui"
        daFicha = criarFilhos(fichaId, vantagens.get(0), dados.getFirst());
        doNpc = criarFilhos(npcId, vantagens.get(0), dados.getFirst());

        corpos = new HashMap<>();
        corpos.put("PUT /api/v1/fichas/{id}", "{\"nome\":\"Outro nome\"}");
        corpos.put("PUT /api/v1/fichas/{id}/aparencia", "{\"altura\":170,\"origem\":\"Fora\"}");
        corpos.put("POST /api/v1/fichas/{id}/duplicar", "{\"novoNome\":\"Cópia\"}");
        corpos.put("POST /api/v1/fichas/{id}/preview", "{\"xp\":10}");
        corpos.put("POST /api/v1/fichas/{id}/vantagens", "{\"vantagemConfigId\":%d}".formatted(vantagens.get(0)));
        corpos.put("PUT /api/v1/fichas/{id}/atributos", "[{\"atributoConfigId\":%d,\"base\":1}]".formatted(atributo));
        corpos.put("PUT /api/v1/fichas/{id}/aptidoes", "[{\"aptidaoConfigId\":%d,\"base\":1}]".formatted(aptidao));
        corpos.put("PUT /api/v1/fichas/{id}/aptidoes/{aptidaoConfigId}/favorita", "{\"favorita\":true}");
        corpos.put("PUT /api/v1/fichas/{id}/vida", "{\"vidaAtual\":3}");
        corpos.put("PUT /api/v1/fichas/{id}/tags", "{\"tags\":[\"Fora\"]}");
        corpos.put("POST /api/v1/fichas/{id}/companheiros", "{\"nome\":\"Íris\",\"tipo\":\"Águia\"}");
        corpos.put("POST /api/v1/fichas/{id}/sessao/acoes", acao("acao-varredura"));
        corpos.put("PUT /api/v1/fichas/{id}/prospeccao",
                "{\"dadoProspeccaoConfigId\":%d,\"quantidade\":9}".formatted(dados.getFirst()));
        corpos.put("POST /api/v1/fichas/{id}/prospeccao/conceder",
                "{\"dadoProspeccaoConfigId\":%d,\"quantidade\":1}".formatted(dados.getFirst()));
        corpos.put("POST /api/v1/fichas/{id}/prospeccao/usar",
                "{\"dadoProspeccaoConfigId\":%d}".formatted(dados.getFirst()));
        corpos.put("PUT /api/v1/fichas/{id}/numero-sorte", "{\"numero\":8}");
        corpos.put("PUT /api/v1/fichas/{id}/renascimentos", "{\"renascimentos\":1,\"ascensoes\":0}");
        corpos.put("POST /api/v1/fichas/{id}/renascimentos", "{\"tipo\":\"RENASCIMENTO\",\"numero\":1}");
        corpos.put("POST /api/v1/fichas/{id}/renascimentos/{ato}/desfazer", "{}");
        corpos.put("PUT /api/v1/fichas/{id}/renascimentos/anteriores", "{\"renascimentos\":1,\"ascensoes\":0}");
        corpos.put("POST /api/v1/fichas/{id}/prospeccao/vinte", "{\"chave\":\"varredura-vinte\"}");
        corpos.put("PUT /api/v1/fichas/{id}/status", "{\"status\":\"MORTA\"}");
        corpos.put("POST /api/v1/fichas/{id}/xp/correcoes", "{\"xp\":10,\"motivo\":\"Acerto\"}");
        corpos.put("PUT /api/v1/fichas/{id}/xp", "{\"xp\":100}");
        corpos.put("POST /api/v1/fichas/{id}/visibilidade", "{\"jogadoresIds\":[],\"substituir\":true}");
        corpos.put("PATCH /api/v1/fichas/{id}/visibilidade/global", "{\"visivelGlobalmente\":false}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens", "{\"itemConfigId\":1}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/kit", "{\"kitId\":1}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/customizado",
                "{\"nome\":\"Corda\",\"raridadeId\":1,\"peso\":1}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/{itemId}/durabilidade", "{\"decremento\":1}");
        corpos.put("PUT /api/v1/fichas/{fichaId}/imagens/{id}", "{\"titulo\":\"Outro\"}");
        corpos.put("POST /api/v1/fichas/{fichaId}/anotacoes",
                "{\"titulo\":\"Nova\",\"conteudo\":\"Texto\",\"tipoAnotacao\":\"JOGADOR\"}");
        corpos.put("PUT /api/v1/fichas/{fichaId}/anotacoes/{id}", "{\"titulo\":\"Outro\"}");
        corpos.put("POST /api/v1/fichas/{fichaId}/anotacao-pastas", "{\"nome\":\"Nova pasta\"}");
        corpos.put("PUT /api/v1/fichas/{fichaId}/anotacao-pastas/{id}", "{\"nome\":\"Outra pasta\"}");
        corpos.put("POST /api/v1/fichas/{fichaId}/habilidades", "{\"nome\":\"Outra\"}");
        corpos.put("PUT /api/v1/fichas/{fichaId}/habilidades/{id}", "{\"nome\":\"Mudada\"}");
        corpos.put("POST /api/v1/fichas/{fichaId}/habilidades/lote",
                "{\"habilidadeConfigIds\":[],\"proprias\":[],\"soEstas\":true}");
        corpos.put("PUT /api/v1/fichas/{fichaId}/kit-inicial", "{\"equipados\":[]}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/{itemId}/transferir",
                "{\"fichaDestinoId\":1,\"quantidade\":1}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/{itemId}/gastar", "{\"quantidade\":1}");
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/gastos/{movimentoId}/desfazer", "{}");
        String efeitoDeItem = "{\"alvo\":\"VIDA\",\"valor\":1,\"nome\":\"Bênção\"}";
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/{itemId}/efeitos", efeitoDeItem);
        corpos.put("PUT /api/v1/fichas/{fichaId}/itens/{itemId}/efeitos/{efeitoId}", efeitoDeItem);
        String dadiva = "{\"tipo\":\"DA_HABILIDADE\",\"habilidadeNome\":\"Punho\"}";
        corpos.put("POST /api/v1/fichas/{fichaId}/itens/{itemId}/dadivas", dadiva);
        corpos.put("PUT /api/v1/fichas/{fichaId}/itens/{itemId}/dadivas/{dadivaId}", dadiva);
        String ajuste = "{\"alvo\":\"VIDA\",\"valor\":1,\"nome\":\"Bênção\"}";
        corpos.put("POST /api/v1/fichas/{fichaId}/ajustes", ajuste);
        corpos.put("PUT /api/v1/fichas/{fichaId}/ajustes/{ajusteId}", ajuste);
        corpos.put("POST /api/v1/fichas/{fichaId}/carteira/movimentos",
                "{\"id\":\"varredura-001\",\"itens\":[{\"moedaId\":1,\"valor\":1}]}");
        corpos.put("POST /api/v1/fichas/{fichaId}/carteira/trocas",
                "{\"id\":\"varredura-002\",\"deMoedaId\":1,\"paraMoedaId\":2,\"quantidade\":100}");
        corpos.put("POST /api/v1/fichas/{fichaId}/condicoes", "{\"condicaoId\":1}");
        corpos.put("PUT /api/v1/fichas/{id}/numero-sorte", "{\"numero\":7}");
        corpos.put("POST /api/v1/fichas/{fichaId}/titulos", "{\"nome\":\"Guardião\"}");
        corpos.put("PUT /api/v1/fichas/{fichaId}/titulos/exibido", "{}");
        String cena = "/api/v1/jogos/{jogoId}/";
        corpos.put("PUT " + cena + "cena/npcs", "{\"fichaIds\":[%d],\"emCena\":true}".formatted(npcId));
        String grupo = "{\"nome\":\"Zz\",\"cor\":\"#000000\",\"fichaIds\":[]}";
        corpos.put("POST " + cena + "npc-grupos", grupo);
        corpos.put("PUT " + cena + "npc-grupos/{grupoId}", grupo);
        corpos.put("PUT " + cena + "npc-grupos/{grupoId}/cena", "{\"emCena\":true}");
        corpos.put("POST " + cena + "cenas", "{\"nome\":\"Zz\"}");
        corpos.put("PUT " + cena + "cenas/{cenaId}", "{\"nome\":\"Zz\"}");
        corpos.put("PUT " + cena + "cenas/mover", "{\"fichaIds\":[%d]}".formatted(npcId));
        String lados = "{\"ladoA\":{\"fichaIds\":[%d]},\"ladoB\":{\"fichaIds\":[%d]}}".formatted(npcId, npcId);
        corpos.put("POST " + cena + "conflitos", lados);
        corpos.put("POST " + cena + "conflitos/previa", lados);
        corpos.put("PUT " + cena + "conflitos/config", "{}");
        sincronizar();
    }

    // ==================== VARREDURA ====================

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Todo endpoint com o id da ficha dá 403 ao dono e não grava nada")
    void todoEndpointRecusaODono(Situacao situacao) throws Exception {
        sairDoJogo(situacao);
        Map<String, List<String>> antes = retrato();
        List<String> erros = new ArrayList<>();

        for (Rota rota : rotasDaFicha()) {
            MvcResult resultado = chamar(jogador, rota, fichaId, daFicha);
            // Só o Mestre: a recusa é a de sempre, pelo papel
            conferir(rota, resultado, !rota.soMestre(), erros);
        }

        assertThat(erros).isEmpty();
        assertThat(retrato()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Quem é Mestre em outro jogo também é recusado, na própria ficha e no NPC revelado a ele")
    void mestreDeOutroJogoNaoEscapa() throws Exception {
        sairDoJogo(Situacao.BANIDO);
        jogador = usuarioRepository.findById(jogador.getId()).orElseThrow();
        jogador.setRole("MESTRE");
        usuarioRepository.save(jogador);
        sincronizar();
        Map<String, List<String>> antes = retrato();
        List<String> erros = new ArrayList<>();

        for (Rota rota : rotasDaFicha()) {
            if (!rota.soMestre()) {
                conferir(rota, chamar(jogador, rota, fichaId, daFicha), true, erros);
            }
            conferir(rota, chamar(jogador, rota, npcId, doNpc), false, erros);
        }

        assertThat(erros).isEmpty();
        assertThat(retrato()).isEqualTo(antes);
    }

    /** BE-86: Mestre do jogo sem participação aprovada não é Mestre dele. */
    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Situacao.class, names = {"BANIDO", "REMOVIDO", "PENDENTE"})
    @DisplayName("Mestre banido, removido ou pendente é recusado em toda rota de ficha e de NPC")
    void mestreForaDoJogoERecusado(Situacao situacao) throws Exception {
        JogoParticipante doMestre = participanteRepository
                .findByJogoIdAndUsuarioIdAndRole(jogo.getId(), mestre.getId(), RoleJogo.MESTRE).orElseThrow();
        if (situacao == Situacao.REMOVIDO) {
            doMestre.delete();
        } else {
            doMestre.setStatus(StatusParticipante.valueOf(situacao.name()));
        }
        participanteRepository.save(doMestre);
        Map<String, List<String>> antes = retrato();
        List<String> erros = new ArrayList<>();

        for (Rota rota : rotasDaFicha()) {
            MvcResult naFicha = chamar(mestre, rota, fichaId, daFicha);
            // Visibilidade só vale para NPC, e isso é dito antes da permissão
            if (!(rota.caminho().contains("/visibilidade") && naFicha.getResponse().getStatus() == 400)) {
                conferir(rota, naFicha, false, erros);
            }
            conferir(rota, chamar(mestre, rota, npcId, doNpc), false, erros);
        }

        assertThat(erros).isEmpty();
        assertThat(retrato()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Controle: participando, o dono lê a ficha e o NPC revelado; desbanido, volta tudo igual")
    void desbanirDevolveOAcesso() throws Exception {
        Map<String, List<String>> antes = retrato();
        conferirLeituras();

        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/banir", jogo.getId(), participacao.getId()))
                .andExpect(status().isOk());
        como(jogador, get("/api/v1/fichas/{id}", fichaId)).andExpect(status().isForbidden());
        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/desbanir", jogo.getId(), participacao.getId()))
                .andExpect(status().isOk());

        conferirLeituras();
        assertThat(retrato()).isEqualTo(antes);
        como(jogador, put("/api/v1/fichas/{id}", fichaId).content("{\"nome\":\"De volta\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("De volta"));
        como(jogador, get("/api/v1/jogos/{j}/fichas/minhas", jogo.getId()))
                .andExpect(jsonPath("$[*].id").value(fichaId.intValue()));
    }

    // ==================== SESSÃO, LISTAS E MESTRE ====================

    @Test
    @DisplayName("Ação guardada sem rede que chega depois do banimento é recusada; desbanido, vale uma vez")
    void acaoAtrasadaERecusada() throws Exception {
        jdbc.update("UPDATE ficha_vida SET vida_atual = 18, vida_total = 18 WHERE ficha_id = ?", fichaId);
        sincronizar();
        agir("acao-antes-1").andExpect(status().isOk()).andExpect(jsonPath("$.estado.vidaAtual").value(13));
        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/banir", jogo.getId(), participacao.getId()))
                .andExpect(status().isOk());

        agir("acao-guardada-1").andExpect(status().isForbidden()).andExpect(jsonPath("$.message").value(FORA));
        // Nem a repetição da que já valeu devolve o estado
        agir("acao-antes-1").andExpect(status().isForbidden());
        como(mestre, get("/api/v1/fichas/{id}/estado-combate", fichaId))
                .andExpect(jsonPath("$.vidaAtual").value(13));

        como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/desbanir", jogo.getId(), participacao.getId()))
                .andExpect(status().isOk());
        agir("acao-guardada-1").andExpect(status().isOk()).andExpect(jsonPath("$.estado.vidaAtual").value(8));
        agir("acao-guardada-1").andExpect(status().isOk()).andExpect(jsonPath("$.estado.vidaAtual").value(8));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("A ficha some das listas de quem saiu e o Mestre continua vendo e gravando")
    void listasEMestre(Situacao situacao) throws Exception {
        for (String lista : List.of("/api/v1/jogos/{j}/fichas/minhas", "/api/v1/jogos/{j}/fichas",
                "/api/v1/jogos/{j}/fichas?nome=Her")) {
            como(jogador, get(lista, jogo.getId())).andExpect(status().isOk())
                    .andExpect(jsonPath("$[?(@.id == %d)]".formatted(fichaId)).isNotEmpty());
        }

        sairDoJogo(situacao);

        for (String lista : List.of("/api/v1/jogos/{j}/fichas/minhas", "/api/v1/jogos/{j}/fichas",
                "/api/v1/jogos/{j}/fichas?nome=Her")) {
            como(jogador, get(lista, jogo.getId())).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        }
        como(mestre, get("/api/v1/jogos/{j}/fichas", jogo.getId()))
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(fichaId)).isNotEmpty());
        como(mestre, get("/api/v1/fichas/{id}/resumo", fichaId)).andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{id}/vida", fichaId).content("{\"vidaAtual\":0}")).andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{id}", fichaId).content("{\"nome\":\"Pelo Mestre\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.jogadorId").value(jogador.getId().intValue()));
    }

    @Test
    @DisplayName("Quem nunca foi dono continua com a recusa de sempre")
    void outrasRecusasNaoMudam() throws Exception {
        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        como(estranho, get("/api/v1/fichas/{id}", fichaId)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("Acesso negado: você não tem permissão para acessar esta ficha."));
    }

    // ==================== APOIO ====================

    private void sairDoJogo(Situacao situacao) throws Exception {
        Long j = jogo.getId();
        Long p = participacao.getId();
        switch (situacao) {
            case BANIDO -> como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/banir", j, p))
                    .andExpect(status().isOk());
            case REMOVIDO -> como(mestre, delete("/api/v1/jogos/{j}/participantes/{p}", j, p))
                    .andExpect(status().isNoContent());
            case PENDENTE -> {
                sairDoJogo(Situacao.REMOVIDO);
                como(mestre, put("/api/v1/jogos/{j}/regras", j).content("{\"entradaComAprovacao\":true}"))
                        .andExpect(status().isOk());
                como(jogador, post("/api/v1/jogos/{j}/participantes/solicitar", j))
                        .andExpect(status().is2xxSuccessful());
            }
            case REJEITADO -> {
                sairDoJogo(Situacao.PENDENTE);
                como(mestre, put("/api/v1/jogos/{j}/participantes/{p}/rejeitar", j, p)).andExpect(status().isOk());
            }
        }
        sincronizar();
        String estado = situacao == Situacao.REMOVIDO ? "APROVADO" : situacao.name();
        assertThat(jdbc.queryForObject("SELECT status FROM jogo_participantes WHERE id = ?", String.class, p))
                .isEqualTo(estado);
    }

    private List<Rota> rotasDaFicha() {
        List<Rota> lista = new ArrayList<>();
        rotas.getHandlerMethods().forEach((info, handler) -> info.getPatternValues().stream()
                .filter(caminho -> caminho.contains("/fichas/{") || caminho.contains("{fichaId}"))
                .forEach(caminho -> info.getMethodsCondition().getMethods().forEach(metodo ->
                        lista.add(new Rota(metodo.name(), caminho, soMestre(handler), temCorpo(handler))))));
        lista.sort(Comparator.comparing(Rota::nome));
        assertThat(lista).as("rotas com o id da ficha").hasSizeGreaterThanOrEqualTo(50);
        return lista;
    }

    private boolean soMestre(HandlerMethod handler) {
        PreAuthorize regra = handler.getMethodAnnotation(PreAuthorize.class);
        return regra != null && regra.value().equals("hasRole('MESTRE')");
    }

    private boolean temCorpo(HandlerMethod handler) {
        return Arrays.stream(handler.getMethodParameters()).anyMatch(p -> p.hasParameterAnnotation(RequestBody.class));
    }

    private MvcResult chamar(Usuario usuario, Rota rota, Long ficha, Map<String, Long> filhos) throws Exception {
        String url = preencher(rota, ficha, filhos);
        if (rota.nome().equals("POST /api/v1/fichas/{fichaId}/imagens")) {
            var envio = multipart(url).file(new MockMultipartFile("arquivo", "a.png", "image/png", new byte[]{1}));
            envio.param("tipoImagem", "GALERIA");
            sincronizar();
            return mockMvc.perform(envio.with(user(usuario.getEmail()).roles(usuario.getRole())))
                    .andReturn();
        }
        var pedido = request(HttpMethod.valueOf(rota.metodo()), url);
        if (rota.temCorpo()) {
            assertThat(corpos).as("Rota nova com corpo: informe um corpo válido para ela").containsKey(rota.nome());
            pedido.content(corpos.get(rota.nome()));
        }
        return como(usuario, pedido).andReturn();
    }

    /** Troca cada variável pelo id do que vem antes dela no caminho: itens/{itemId}, vantagens/{vid}... */
    private String preencher(Rota rota, Long ficha, Map<String, Long> filhos) {
        Matcher variavel = VARIAVEL.matcher(rota.caminho());
        StringBuilder url = new StringBuilder();
        while (variavel.find()) {
            String recurso = variavel.group(1);
            Long id = recurso.equals("fichas") ? ficha : filhos.get(recurso);
            assertThat(id).as("Rota nova %s: crie um registro de '%s' para ela", rota.nome(), recurso).isNotNull();
            variavel.appendReplacement(url, recurso + "/" + id);
        }
        return variavel.appendTail(url).toString();
    }

    private void conferir(Rota rota, MvcResult resultado, boolean foraDoJogo, List<String> erros) {
        int codigo = resultado.getResponse().getStatus();
        String corpo = new String(resultado.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        if (codigo != 403 || (foraDoJogo && !corpo.contains(FORA))) {
            erros.add(rota.nome() + " -> " + codigo + " " + corpo);
        }
    }

    private void conferirLeituras() throws Exception {
        for (Rota rota : rotasDaFicha()) {
            if (rota.metodo().equals("GET") && !rota.soMestre()) {
                assertThat(chamar(jogador, rota, fichaId, daFicha).getResponse().getStatus())
                        .as(rota.nome()).isEqualTo(200);
            }
            if (LEITURAS_DE_NPC.contains(rota.nome())) {
                assertThat(chamar(jogador, rota, npcId, doNpc).getResponse().getStatus())
                        .as("NPC " + rota.nome()).isEqualTo(200);
            }
        }
    }

    private ResultActions agir(String id) throws Exception {
        return como(jogador, post("/api/v1/fichas/{id}/sessao/acoes", fichaId).content(acao(id)));
    }

    private String acao(String id) {
        return "{\"acoes\":[{\"id\":\"%s\",\"tipo\":\"VIDA\",\"valor\":-5}]}".formatted(id);
    }

    /** Um registro de cada coisa que pertence à ficha, pela parte do caminho que a identifica. */
    private Map<String, Long> criarFilhos(Long idDaFicha, Long vantagemConfigId, Long dadoId) {
        Ficha ficha = entityManager.find(Ficha.class, idDaFicha);
        Usuario autor = entityManager.find(Usuario.class, jogador.getId());
        VantagemConfig config = entityManager.find(VantagemConfig.class, vantagemConfigId);

        FichaVantagem vantagem = FichaVantagem.builder().ficha(ficha).vantagemConfig(config)
                .nivelAtual(1).custoPago(0).concedidoPeloMestre(false).origem(OrigemVantagem.JOGADOR).build();
        FichaItem item = FichaItem.builder().ficha(ficha).nome("Espada").duracaoAtual(5).build();
        FichaImagem imagem = FichaImagem.builder().ficha(ficha).chave("i")
               .tipoImagem(TipoImagem.GALERIA).build();
        AnotacaoPasta pasta = AnotacaoPasta.builder().ficha(ficha).nome("Pasta").build();
        FichaAnotacao anotacao = FichaAnotacao.builder().ficha(ficha).autor(autor).titulo("Minha")
                .conteudo("Texto").tipoAnotacao(TipoAnotacao.JOGADOR).build();
        FichaProspeccao dado = entityManager.createQuery("SELECT p FROM FichaProspeccao p "
                        + "WHERE p.ficha.id = :ficha AND p.dadoProspeccaoConfig.id = :dado", FichaProspeccao.class)
                .setParameter("ficha", idDaFicha).setParameter("dado", dadoId).getSingleResult();
        dado.setQuantidade(2);
        ProspeccaoUso uso = ProspeccaoUso.builder().fichaProspeccao(dado).build();
        FichaAjuste ajusteDaFicha = FichaAjuste.builder().ficha(ficha).alvo(AlvoEfeito.VIDA).valor(1)
                .nome("Bênção").categoria(CategoriaAjuste.OUTROS).build();
        FichaItemEfeito efeito = FichaItemEfeito.builder().fichaItem(item).alvo(AlvoEfeito.VIDA).valor(1)
                .nome("Bênção").build();
        FichaItemDadiva dadivaDoItem = FichaItemDadiva.builder().fichaItem(item)
                .tipoEfeito(TipoItemEfeito.DA_HABILIDADE).dadiva(Dadiva.builder().habilidadeNome("Golpe").build())
                .build();
        FichaTitulo titulo = FichaTitulo.builder().ficha(ficha).nome("Guardião").build();
        FichaHabilidade habilidade = FichaHabilidade.builder().ficha(ficha).nome("Golpe").build();
        CondicaoConfig caido = entityManager.createQuery("SELECT c FROM CondicaoConfig c "
                        + "WHERE c.jogo.id = :jogo AND c.jogadorPodeAplicar = true ORDER BY c.id", CondicaoConfig.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
        FichaCondicao condicao = FichaCondicao.builder().ficha(ficha).condicao(caido).acumulos(1)
                .duracaoTipo(caido.getDuracaoTipo()).build();
        FichaRenascimento ato = FichaRenascimento.builder().ficha(ficha).tipo(TipoRenascimento.RENASCIMENTO).numero(1)
                .nivelAntes(35).xpAntes(0).foto(new FotoDoRenascimento(List.of(), List.of())).autorNome("Mestre").build();
        FichaItemMovimento gasto = FichaItemMovimento.builder().fichaId(idDaFicha).tipo(TipoMovimentoItem.GASTOU)
                .itemId(1L).itemNome("Flecha").quantidade(1).build();
        for (Object filho : List.of(vantagem, item, efeito, imagem, pasta, anotacao, uso, ajusteDaFicha, titulo,
                habilidade, condicao, ato, gasto, dadivaDoItem)) {
            entityManager.persist(filho);
        }
        sincronizar();
        return Map.ofEntries(
                Map.entry("condicoes", condicao.getId()),
                Map.entry("aptidoes", ids("SELECT a FROM AptidaoConfig a WHERE a.jogo.id = :jogo ORDER BY a.id",
                        AptidaoConfig.class, AptidaoConfig::getId).getFirst()),
                Map.entry("renascimentos", ato.getId()),
                Map.entry("habilidades", habilidade.getId()),
                Map.entry("titulos", titulo.getId()),
                Map.entry("efeitos", efeito.getId()),
                Map.entry("dadivas", dadivaDoItem.getId()),
                Map.entry("ajustes", ajusteDaFicha.getId()),
                Map.entry("vantagens", vantagem.getId()),
                Map.entry("insolitus", vantagemConfigId),
                Map.entry("itens", item.getId()),
                Map.entry("gastos", gasto.getId()),
                Map.entry("imagens", imagem.getId()),
                Map.entry("anotacao-pastas", pasta.getId()),
                Map.entry("anotacoes", anotacao.getId()),
                Map.entry("usos", uso.getId()),
                // A recusa de acesso vem antes de procurar o ganho
                Map.entry("ganhos", 1L),
                Map.entry("visibilidade", jogador.getId()));
    }

    private <T> List<Long> ids(String consulta, Class<T> tipo, Function<T, Long> id) {
        return entityManager.createQuery(consulta, tipo).setParameter("jogo", jogo.getId())
                .getResultList().stream().map(id).toList();
    }

    /** Conteúdo de toda tabela da ficha, para provar que a recusa não deixou nada gravado. */
    private Map<String, List<String>> retrato() {
        sincronizar();
        Map<String, List<String>> tabelas = new TreeMap<>();
        for (String tabela : jdbc.queryForList("""
                SELECT DISTINCT table_name FROM information_schema.columns
                WHERE LOWER(column_name) IN ('ficha_id', 'ficha_prospeccao_id') OR LOWER(table_name) = 'fichas'
                """, String.class)) {
            if (!tabela.toLowerCase().endsWith("_aud")) {
                tabelas.put(tabela, jdbc.queryForList("SELECT * FROM " + tabela).stream()
                        .map(linha -> new TreeMap<>(linha).toString()).sorted().toList());
            }
        }
        assertThat(tabelas.size()).isGreaterThan(10);
        return tabelas;
    }
}
