package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** BE-31: varre as rotas de configuração que o Spring conhece. Rota nova sem conferência do jogo falha aqui. */
@DisplayName("Configuração só para quem é do jogo")
class ConfiguracaoSoDoJogoIntegrationTest extends ContratoMvcTestBase {

    private static final Pattern VARIAVEL = Pattern.compile("([^/{}]+)/\\{([^}]+)}");
    private static final String CONFIG = "/api/v1/configuracoes";

    /** Dono do registro, pela parte do endereço que vem antes do id. */
    private static final Map<String, Class<?>> DONOS = Map.ofEntries(
            Map.entry("condicoes", CondicaoConfig.class),
            Map.entry("badalares", br.com.hydroom.rpg.fichacontrolador.model.BadalarConfig.class),
            Map.entry("atributos", AtributoConfig.class), Map.entry("aptidoes", AptidaoConfig.class),
            Map.entry("bonus", BonusConfig.class), Map.entry("classes", ClassePersonagem.class),
            Map.entry("dados-prospeccao", DadoProspeccaoConfig.class), Map.entry("generos", GeneroConfig.class),
            Map.entry("indoles", IndoleConfig.class), Map.entry("membros-corpo", MembroCorpoConfig.class),
            Map.entry("moedas", MoedaConfig.class),
            Map.entry("niveis", NivelConfig.class), Map.entry("presencas", PresencaConfig.class),
            Map.entry("racas", Raca.class), Map.entry("tipos-aptidao", TipoAptidao.class),
            Map.entry("vantagens", VantagemConfig.class), Map.entry("npc-dificuldades", NpcDificuldadeConfig.class),
            Map.entry("companheiro-modelos", CompanheiroModeloConfig.class),
            Map.entry("raridades-item", RaridadeItemConfig.class), Map.entry("tipos-item", TipoItemConfig.class),
            Map.entry("itens", ItemConfig.class), Map.entry("categorias-vantagem", CategoriaVantagem.class),
            Map.entry("pontos-vantagem", PontosVantagemConfig.class), Map.entry("habilidades", HabilidadeConfig.class),
            Map.entry("kits", br.com.hydroom.rpg.fichacontrolador.model.KitConfig.class));

    @MockitoBean private ArmazenamentoImagens armazenamento;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping rotas;

    private Usuario outroMestre;
    private Jogo outroJogo;
    private Map<String, Long> ids;

    enum Situacao { MESTRE_DE_OUTRO_JOGO, BANIDO, PENDENTE, REJEITADO, REMOVIDO, NUNCA_ENTROU,
        MESTRE_BANIDO, MESTRE_PENDENTE, MESTRE_REMOVIDO }

    private record Rota(String metodo, String caminho, HandlerMethod handler) {
        boolean leitura() {
            return metodo.equals("GET");
        }

        String nome() {
            return metodo + " " + caminho;
        }
    }

    @BeforeEach
    void montar() throws Exception {
        outroMestre = criarUsuario("Mestre de fora", "MESTRE");
        outroJogo = criarJogo(outroMestre, "Outro jogo " + UUID.randomUUID());
        // O jogo nasce com as prontas: o registro do teste é o que ele cria, não o primeiro
        Long corte = ((Number) ler(como(mestre, post("/api/jogos/{j}/config/habilidades", jogo.getId())
                .content("{\"nome\":\"Corte\",\"ordemExibicao\":1}")).andExpect(status().isCreated()), "$.id"))
                .longValue();
        como(mestre, post(CONFIG + "/npc-dificuldades")
                .content("{\"jogoId\":%d,\"nome\":\"Chefe\",\"foco\":\"FISICO\",\"ordemExibicao\":1}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        como(mestre, post(CONFIG + "/companheiro-modelos")
                .content("{\"jogoId\":%d,\"nome\":\"Lobo\",\"ordemExibicao\":1}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        ids = new HashMap<>();
        DONOS.forEach((parte, tipo) -> ids.put(parte, primeiro(tipo, jogo)));
        ids.put("habilidades", corte);
        // A leitura do arquivo da imagem só responde 200 se houver imagem
        for (String parte : List.of("racas", "itens")) {
            ((ComImagem) entityManager.find(DONOS.get(parte), ids.get(parte)))
                    .setImagem(new ImagemDoCadastro("chave-" + parte, null));
        }
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> Optional.of(
                new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(new byte[]{1}), 1)));
    }

    // ==================== ESCRITA ====================

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Toda escrita recusa quem não é do jogo, mesmo com conta de Mestre")
    void escritaRecusaQuemEstaFora(Situacao situacao) throws Exception {
        recusar(fora(situacao), rotas(false));
    }

    @Test
    @DisplayName("Participante com conta de Mestre só escreve habilidades")
    void participanteSoEscreveHabilidades() throws Exception {
        Usuario participante = criarUsuario("Mestre que joga aqui", "MESTRE");
        participar(jogo, participante, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        // Trazer as prontas é só do Mestre do jogo
        recusar(participante, rotas(false).stream().filter(r -> !r.caminho().contains("/habilidades")
                || r.caminho().endsWith("/habilidades/padrao")).toList());
        escreverHabilidades(participante);

        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        escreverHabilidades(jogador);
    }

    @Test
    @DisplayName("O Mestre do jogo passa pela conferência em toda escrita")
    void mestreDoJogoEscreve() throws Exception {
        List<String> erros = new ArrayList<>();
        for (Rota rota : rotas(false)) {
            int codigo = chamar(mestre, rota, jogo.getId());
            if (codigo == 403 || codigo >= 500) erros.add(rota.nome() + " -> " + codigo);
        }
        assertThat(erros).isEmpty();
    }

    @Test
    @DisplayName("Endereço com um jogo e registro de outro responde 404 e nada muda")
    void jogoDoEnderecoDiferente() throws Exception {
        participar(outroJogo, mestre, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        List<String> erros = new ArrayList<>();
        for (Rota rota : rotas(false)) {
            if (!rota.caminho().contains("{jogoId}") || !rota.caminho().contains("{id}")
                    && !rota.caminho().contains("{vantagemId}")) continue;
            int codigo = chamar(mestre, rota, outroJogo.getId());
            if (codigo != 404) erros.add(rota.nome() + " -> " + codigo);
        }
        assertThat(erros).isEmpty();
        como(mestre, get("/api/jogos/{j}/config/habilidades/{id}", jogo.getId(), ids.get("habilidades")))
                .andExpect(jsonPath("$.nome").value("Corte"));
    }

    @Test
    @DisplayName("Pré-requisito e efeito de outro jogo não saem pelo endereço de uma vantagem minha")
    void filhoDeOutroJogo() throws Exception {
        String prerequisitos = CONFIG + "/vantagens/{v}/prerequisitos";
        String efeitos = "/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos";
        Long vantagem = ids.get("vantagens");
        Long minha = primeiro(VantagemConfig.class, outroJogo);
        Long prerequisito = criarEObterId(prerequisitos, "{\"tipo\":\"NIVEL\",\"valorMinimo\":2}", vantagem);
        Long efeito = criarEObterId(efeitos, "{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":1}", jogo.getId(), vantagem);

        como(outroMestre, delete(prerequisitos + "/{id}", minha, prerequisito)).andExpect(status().isNotFound());
        como(outroMestre, delete(efeitos + "/{id}", outroJogo.getId(), minha, efeito)).andExpect(status().isNotFound());

        como(mestre, delete(prerequisitos + "/{id}", vantagem, prerequisito)).andExpect(status().isNoContent());
        como(mestre, delete(efeitos + "/{id}", jogo.getId(), vantagem, efeito)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("ADMIN fora do jogo continua editando")
    void adminEdita() throws Exception {
        Usuario admin = criarUsuario("Admin", "ADMIN");
        como(admin, put(CONFIG + "/generos/{id}", ids.get("generos"))
                .content("{\"nome\":\"Do admin\"}")).andExpect(status().isOk());
        como(admin, post("/api/jogos/{j}/config/habilidades/padrao", jogo.getId())
                .content("{\"classeIds\":[%d]}".formatted(ids.get("classes")))).andExpect(status().isOk());
    }

    // ==================== LEITURA ====================

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Toda leitura recusa quem não é do jogo")
    void leituraRecusaQuemEstaFora(Situacao situacao) throws Exception {
        recusar(fora(situacao), rotas(true));
    }

    @Test
    @DisplayName("Participante lê tudo, menos dificuldades de NPC, modelos de companheiro, Badalares e o catálogo e as habilidades do padrão; e a conferência custa no máximo uma ida ao banco")
    void participanteLe() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Usuario admin = criarUsuario("Admin", "ADMIN");
        // Com os itens do Mestre escondidos o jogador paga o filtro; aqui só se mede a conferência
        entityManager.createQuery("update RegrasJogo r set r.jogadorVeItensDoMestre = true").executeUpdate();
        Statistics idas = estatisticas();
        List<String> erros = new ArrayList<>();
        for (Rota rota : rotas(true)) {
            boolean npc = rota.caminho().contains("npc-dificuldades")
                    || rota.caminho().contains("companheiro-modelos")
                    || rota.caminho().contains("/badalares")
                    || rota.caminho().endsWith("/itens/padrao")
                    || rota.caminho().endsWith("/itens/padrao/atualizacao")
                    || rota.caminho().endsWith("/habilidades/padrao");
            int codigo = chamar(jogador, rota, jogo.getId());
            if (codigo != (npc ? 403 : 200)) erros.add("Jogador " + rota.nome() + " -> " + codigo);

            if (chamar(mestre, rota, jogo.getId()) != 200) erros.add("Mestre " + rota.nome());
            long comConferencia = idas.getPrepareStatementCount();
            // O ADMIN não é conferido: a diferença entre os dois é o custo da conferência
            if (chamar(admin, rota, jogo.getId()) != 200) erros.add("ADMIN " + rota.nome());
            long custo = comConferencia - idas.getPrepareStatementCount();
            if (custo != 1) erros.add("Custo de " + rota.nome() + " -> " + custo);
        }
        assertThat(erros).isEmpty();
    }

    @Test
    @DisplayName("Registro excluído responde 404 também nas sub-listas")
    void registroExcluido() throws Exception {
        Long classe = criarEObterId(CONFIG + "/classes",
                "{\"jogoId\":%d,\"nome\":\"Classe passageira\"}".formatted(jogo.getId()));
        como(mestre, post(CONFIG + "/classes/{id}/pontos-config", classe)
                .content("{\"nivel\":1,\"pontosAtributo\":1,\"pontosVantagem\":1}")).andExpect(status().isCreated());
        como(mestre, delete(CONFIG + "/classes/{id}", classe)).andExpect(status().isNoContent());

        for (Usuario quem : List.of(mestre, fora(Situacao.BANIDO))) {
            como(quem, get(CONFIG + "/classes/{id}/pontos-config", classe)).andExpect(status().isNotFound());
        }
    }

    // ==================== AJUSTES DA FICHA ====================

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Ajustes da ficha: quem não é do jogo não lê nem grava")
    void ajustesRecusamQuemEstaFora(Situacao situacao) throws Exception {
        recusarAjustes(fora(situacao), rotasDeAjuste());
    }

    @Test
    @DisplayName("Ajustes da ficha: só o Mestre do jogo grava, mesmo que o participante tenha conta de Mestre")
    void ajustesSoOMestreDoJogoGrava() throws Exception {
        Usuario participante = criarUsuario("Mestre que joga aqui", "MESTRE");
        participar(jogo, participante, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        recusarAjustes(participante, rotasDeAjuste().stream().filter(r -> !r.leitura()).toList());
    }

    private List<Rota> rotasDeAjuste() {
        List<Rota> lista = new ArrayList<>();
        rotas.getHandlerMethods().forEach((info, handler) -> {
            if (handler.getBeanType() != FichaAjusteController.class) return;
            info.getPatternValues().forEach(caminho -> info.getMethodsCondition().getMethods().forEach(metodo ->
                    lista.add(new Rota(metodo.name(), caminho, handler))));
        });
        assertThat(lista).hasSizeGreaterThanOrEqualTo(4);
        return lista;
    }

    private void recusarAjustes(Usuario quem, List<Rota> lista) throws Exception {
        // À vista de todos: o NPC escondido responde 404 antes de chegar à permissão do ajuste
        Long ficha = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Alvo %s\",\"visivelGlobalmente\":true}".formatted(jogo.getId(), UUID.randomUUID())))
                .andExpect(status().isCreated()), "$.id")).longValue();
        List<String> erros = new ArrayList<>();
        for (Rota rota : lista) {
            var pedido = request(HttpMethod.valueOf(rota.metodo()),
                    rota.caminho().replace("{fichaId}", ficha.toString()).replace("{ajusteId}", "0"))
                    .content("{\"alvo\":\"VIDA\",\"valor\":1,\"nome\":\"Zzz\"}");
            sincronizar();
            int codigo = como(quem, pedido).andReturn().getResponse().getStatus();
            if (codigo != 403) erros.add(rota.nome() + " -> " + codigo);
        }
        assertThat(erros).isEmpty();
    }

    // ==================== FAIXAS DE PESO ====================

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Faixas de peso: quem não é do jogo não lê nem grava")
    void faixasDePesoRecusamQuemEstaFora(Situacao situacao) throws Exception {
        Usuario quem = fora(situacao);
        String url = "/api/v1/jogos/{id}/regras/faixas-carga";
        como(quem, get(url, jogo.getId())).andExpect(status().isForbidden());
        como(quem, put(url, jogo.getId()).content("{\"faixas\":[]}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Faixas de peso: o participante lê, só o Mestre do jogo grava e o pedido é validado")
    void faixasDePesoPelaApi() throws Exception {
        String url = "/api/v1/jogos/{id}/regras/faixas-carga";
        Usuario participante = criarUsuario("Mestre que joga aqui", "MESTRE");
        participar(jogo, participante, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        String pedido = "{\"faixas\":[{\"aPartirDe\":120,\"penalidades\":[{\"alvo\":\"VIDA\",\"valor\":3}]}]}";

        como(participante, get(url, jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].aPartirDe").value(100));
        como(participante, put(url, jogo.getId()).content(pedido)).andExpect(status().isForbidden());
        como(mestre, put(url, jogo.getId()).content(pedido.replace("120", "99"))).andExpect(status().isBadRequest());
        como(mestre, put(url, jogo.getId()).content(pedido)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].penalidades[0].alvoNome").value("Vida"));
    }

    // ==================== JOGO E PARTICIPANTES ====================

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Jogo e participantes não aparecem para quem não é do jogo")
    void jogoEParticipantesRecusam(Situacao situacao) throws Exception {
        Usuario quem = fora(situacao);
        como(quem, get("/api/v1/jogos/{id}", jogo.getId())).andExpect(status().isForbidden());
        como(quem, get("/api/v1/jogos/{id}/participantes", jogo.getId())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Aprovado e Mestre leem o jogo e os participantes; o pendente ainda vê o próprio pedido")
    void jogoEParticipantesDeQuemParticipa() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        for (Usuario quem : List.of(mestre, jogador)) {
            como(quem, get("/api/v1/jogos/{id}", jogo.getId())).andExpect(status().isOk());
            como(quem, get("/api/v1/jogos/{id}/participantes", jogo.getId())).andExpect(status().isOk());
        }
        como(criarUsuario("Admin", "ADMIN"), get("/api/v1/jogos/{id}/participantes", jogo.getId()))
                .andExpect(status().isOk());
        como(fora(Situacao.PENDENTE), get("/api/v1/jogos/{id}/participantes/meu-status", jogo.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    // ==================== APOIO ====================

    /** Sempre com conta de Mestre: a recusa tem de vir do jogo, não do papel da conta. */
    private Usuario fora(Situacao situacao) {
        if (situacao == Situacao.MESTRE_DE_OUTRO_JOGO) return outroMestre;
        Usuario usuario = criarUsuario(situacao.name(), "MESTRE");
        switch (situacao) {
            case BANIDO, PENDENTE, REJEITADO -> participar(jogo, usuario, RoleJogo.JOGADOR,
                    StatusParticipante.valueOf(situacao.name()));
            case REMOVIDO -> entityManager.merge(
                    participar(jogo, usuario, RoleJogo.JOGADOR, StatusParticipante.APROVADO)).delete();
            case MESTRE_BANIDO -> participar(jogo, usuario, RoleJogo.MESTRE, StatusParticipante.BANIDO);
            case MESTRE_PENDENTE -> participar(jogo, usuario, RoleJogo.MESTRE, StatusParticipante.PENDENTE);
            case MESTRE_REMOVIDO -> entityManager.merge(
                    participar(jogo, usuario, RoleJogo.MESTRE, StatusParticipante.APROVADO)).delete();
            default -> { }
        }
        return usuario;
    }

    /** Recusa com 403 e uma única ida ao banco, também quando o endereço traz um jogo do próprio usuário. */
    private void recusar(Usuario quem, List<Rota> lista) throws Exception {
        Statistics idas = estatisticas();
        List<String> erros = new ArrayList<>();
        for (Rota rota : lista) {
            int codigo = chamar(quem, rota, jogo.getId());
            long total = idas.getPrepareStatementCount();
            if (codigo != 403 || total != 1) erros.add(rota.nome() + " -> " + codigo + ", idas ao banco: " + total);
            if (quem == outroMestre && rota.caminho().matches(".*\\{jogoId}.*\\{.*")) {
                codigo = chamar(quem, rota, outroJogo.getId());
                if (codigo != 403) erros.add(rota.nome() + " com o jogo dele no endereço -> " + codigo);
            }
        }
        assertThat(erros).isEmpty();
    }

    private void escreverHabilidades(Usuario quem) throws Exception {
        String url = "/api/jogos/{j}/config/habilidades";
        Long id = ((Number) ler(como(quem, post(url, jogo.getId())
                .content("{\"nome\":\"De %s\",\"ordemExibicao\":2}".formatted(quem.getNome())))
                .andExpect(status().isCreated()), "$.id")).longValue();
        como(quem, put(url + "/{id}", jogo.getId(), id).content("{\"descricao\":\"d\"}")).andExpect(status().isOk());
        como(quem, delete(url + "/{id}", jogo.getId(), id)).andExpect(status().isNoContent());
    }

    /** Filhos antes dos donos e exclusões por último, para o Mestre poder percorrer todas. */
    private List<Rota> rotas(boolean leitura) {
        List<Rota> lista = new ArrayList<>();
        rotas.getHandlerMethods().forEach((info, handler) -> {
            if (!handler.getBeanType().getPackageName().endsWith("controller.configuracao")) return;
            info.getPatternValues().forEach(caminho -> info.getMethodsCondition().getMethods().forEach(metodo ->
                    lista.add(new Rota(metodo.name(), caminho, handler))));
        });
        lista.removeIf(rota -> rota.leitura() != leitura);
        lista.sort(Comparator.comparing((Rota r) -> r.metodo().equals("DELETE"))
                .thenComparing(r -> -r.caminho().split("/").length).thenComparing(Rota::nome));
        assertThat(lista).hasSizeGreaterThanOrEqualTo(leitura ? 55 : 90);
        return lista;
    }

    private int chamar(Usuario quem, Rota rota, Long jogoDoEndereco) throws Exception {
        var pedido = request(HttpMethod.valueOf(rota.metodo()), preencher(rota, jogoDoEndereco))
                .param("jogoId", jogo.getId().toString());
        for (MethodParameter parametro : rota.handler().getMethodParameters()) {
            if (parametro.hasParameterAnnotation(RequestBody.class)) {
                pedido.content(corpo(parametro.getParameterType()));
            }
        }
        sincronizar();
        estatisticas().clear();
        return como(quem, pedido).andReturn().getResponse().getStatus();
    }

    /** O id do dono é real. O do filho não importa: a recusa vem antes de procurá-lo. */
    private String preencher(Rota rota, Long jogoDoEndereco) {
        Matcher variavel = VARIAVEL.matcher(rota.caminho());
        StringBuilder url = new StringBuilder();
        boolean temDono = false;
        while (variavel.find()) {
            String parte = variavel.group(1);
            Long id = parte.equals("jogos") ? jogoDoEndereco : temDono ? Long.valueOf(0) : ids.get(parte);
            assertThat(id).as("Rota nova %s: diga em DONOS de quem é '%s'", rota.nome(), parte).isNotNull();
            temDono |= !parte.equals("jogos");
            variavel.appendReplacement(url, parte + "/" + id);
        }
        return variavel.appendTail(url).toString();
    }

    /** Só os campos obrigatórios. A validação vem antes da conferência: corpo inválido daria 400. */
    private String corpo(Class<?> tipo) throws NoSuchFieldException {
        StringJoiner campos = new StringJoiner(",", "{", "}");
        for (RecordComponent campo : tipo.getRecordComponents()) {
            var declarado = tipo.getDeclaredField(campo.getName());
            if (campo.getName().equals("jogoId")) {
                campos.add("\"jogoId\":" + jogo.getId());
            } else if (declarado.isAnnotationPresent(NotNull.class) || declarado.isAnnotationPresent(NotBlank.class)
                    || declarado.isAnnotationPresent(NotEmpty.class)) {
                campos.add("\"" + campo.getName() + "\":" + valor(campo.getName(), campo.getGenericType()));
            }
        }
        return campos.toString();
    }

    private String valor(String nome, Type tipo) throws NoSuchFieldException {
        if (tipo instanceof ParameterizedType lista) {
            Class<?> item = (Class<?>) lista.getActualTypeArguments()[0];
            return "[" + (item == String.class ? "\"Zzz\"" : item == Long.class ? "1" : corpo(item)) + "]";
        }
        Class<?> classe = (Class<?>) tipo;
        if (classe == String.class) return nome.equals("cor") ? "\"#112233\"" : "\"Zzz\"";
        if (classe == Boolean.class) return "true";
        if (classe.isEnum()) return "\"" + ((Enum<?>) classe.getEnumConstants()[0]).name() + "\"";
        return "1";
    }

    private Long primeiro(Class<?> tipo, Jogo dono) {
        return entityManager.createQuery("SELECT r.id FROM " + tipo.getSimpleName()
                        + " r WHERE r.jogo.id = :jogo ORDER BY r.id", Long.class)
                .setParameter("jogo", dono.getId()).setMaxResults(1).getSingleResult();
    }

    private Statistics estatisticas() {
        Statistics estatisticas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        return estatisticas;
    }
}
