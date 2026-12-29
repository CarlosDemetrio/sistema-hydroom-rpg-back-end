package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.service.ReordenacaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ResolvableType;
import org.springframework.data.repository.Repository;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Service;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Toda gravação de configuração soma a versão das regras e avisa o jogo")
class VersaoDasRegrasTest extends LigacaoTestBase {

    private static final String API = "/api/v1/configuracoes/";

    @Autowired private ReordenacaoService reordenacao;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.ConteudoProntoService conteudoPronto;

    private long versao() {
        return jdbc.queryForObject("select versao_regras from jogos where id = ?", Long.class, jogo.getId());
    }

    /** Um pedido, uma versão a mais e um aviso para todos. */
    private String grava(org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder<?> pedido) throws Exception {
        long antes = versao();
        String corpo = pedir(mestre, pedido);
        assertThat(versao()).as(corpo).isEqualTo(antes + 1);
        assertThat(enviados())
                .containsExactly("regras [dono, mestre, outro] O Mestre mudou as regras do jogo");
        return corpo;
    }

    private Long cria(MockHttpServletRequestBuilder pedido) throws Exception {
        return ((Number) com.jayway.jsonpath.JsonPath.read(grava(pedido), "$.id")).longValue();
    }

    private Long criarAtualizarExcluir(String url, String criar, String atualizar) throws Exception {
        Long id = cria(post(url).content(criar));
        grava(put(url + "/{id}", id).content(atualizar));
        grava(delete(url + "/{id}", id));
        return id;
    }

    private String comJogo(String campos) {
        return "{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos);
    }

    private Long novo(String recurso, String campos) throws Exception {
        return cria(post(API + recurso).content(comJogo(campos)));
    }

    @Test
    @DisplayName("configurações simples: criar, atualizar e excluir")
    void configuracoes() throws Exception {
        String ordem = "{\"ordemExibicao\":91}";
        String nomeado = "\"nome\":\"Zz\",\"ordemExibicao\":90";
        for (String recurso : List.of("tipos-aptidao", "classes", "generos", "indoles", "presencas", "racas")) {
            criarAtualizarExcluir(API + recurso, comJogo(nomeado), ordem);
        }
        criarAtualizarExcluir(API + "atributos",
                comJogo("\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\",\"ordemExibicao\":90"), ordem);
        criarAtualizarExcluir(API + "aptidoes",
                comJogo(nomeado + ",\"tipoAptidaoId\":" + umId("tipo_aptidao")), ordem);
        criarAtualizarExcluir(API + "bonus",
                comJogo("\"nome\":\"Zz\",\"sigla\":\"ZZB\",\"formulaBase\":\"1\",\"ordemExibicao\":90"), ordem);
        criarAtualizarExcluir(API + "dados-prospeccao", comJogo(nomeado + ",\"numeroFaces\":6"), ordem);
        criarAtualizarExcluir(API + "membros-corpo", comJogo(nomeado + ",\"porcentagemVida\":0.1"), ordem);
        criarAtualizarExcluir(API + "niveis",
                comJogo("\"nivel\":90,\"xpNecessaria\":9000000,\"pontosAtributo\":0,\"pontosAptidao\":0,"
                        + "\"limitadorAtributo\":99"), "{\"limitadorAtributo\":100}");
        criarAtualizarExcluir(API + "vantagens",
                comJogo("\"nome\":\"Zz\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"tipoVantagem\":\"VANTAGEM\""),
                ordem);
        criarAtualizarExcluir(API + "raridades-item",
                comJogo(nomeado + ",\"cor\":\"#000000\",\"podeJogadorAdicionar\":true"), ordem);
        criarAtualizarExcluir(API + "tipos-item",
                comJogo(nomeado + ",\"categoria\":\"AVENTURA\",\"requerDuasMaos\":false"), ordem);
        criarAtualizarExcluir(API + "itens",
                comJogo(nomeado + ",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1,\"ordemExibicao\":90"
                        .formatted(umId("raridade_item_configs"), umId("tipo_item_configs"))), ordem);
        criarAtualizarExcluir(API + "kits", comJogo(nomeado + ",\"pecas\":[{\"itemConfigId\":%d,\"quantidade\":1}]"
                .formatted(umId("item_configs"))), ordem);
        criarAtualizarExcluir(API + "moedas", comJogo("\"nome\":\"Zz\",\"cor\":\"#000000\""), "{\"relacao\":5}");
        criarAtualizarExcluir(API + "npc-dificuldades", comJogo(nomeado + ",\"foco\":\"FISICO\""), ordem);
        criarAtualizarExcluir(API + "companheiro-modelos", comJogo(nomeado), ordem);

        criarAtualizarExcluir(API + "condicoes",
                comJogo(nomeado + ",\"cor\":\"#000000\",\"duracaoTipo\":\"ATE_RETIRAR\""), ordem);
        // Só há o que criar (e avisar) se faltar alguma do padrão
        grava(delete(API + "condicoes/{id}", umId("condicoes_config")));
        grava(post("/api/v1/jogos/" + jogo.getId() + "/configuracoes/condicoes/padrao"));
        String doJogo = "/api/jogos/" + jogo.getId() + "/config/";
        criarAtualizarExcluir(doJogo + "categorias-vantagem", comJogo(nomeado), ordem);
        criarAtualizarExcluir(doJogo + "pontos-vantagem", comJogo("\"nivel\":90,\"pontosGanhos\":1"),
                "{\"pontosGanhos\":2}");
        criarAtualizarExcluir(API + "badalares", comJogo("\"nome\":\"Zz\",\"tipo\":\"AVANCADO\""), "{\"treino\":\"x\"}");
        criarAtualizarExcluir(doJogo + "habilidades", "{\"nome\":\"Zz\",\"ordemExibicao\":90}", ordem);
    }

    @Test
    @DisplayName("habilidades prontas: um pedido, uma versão")
    void habilidadesPadrao() throws Exception {
        // Jogo novo já as tem: saem duas, a evolução e de quem ela evoluiu
        String base = "/api/jogos/" + jogo.getId() + "/config/habilidades";
        for (String nome : List.of("A Grande Migração", "Machado de Pedra")) {
            jdbc.update("update habilidade_config set deleted_at = current_timestamp, evolui_de_id = null "
                    + "where jogo_id = ? and (nome = ? or evolui_de_id in "
                    + "(select id from habilidade_config where jogo_id = ? and nome = ?))",
                    jogo.getId(), nome, jogo.getId(), nome);
        }
        grava(post(base + "/padrao").content("{\"classeIds\":[%d]}".formatted(jdbc.queryForObject(
                "select id from classes_personagem where jogo_id = ? and nome = 'Caçador'", Long.class,
                jogo.getId()))));
    }

    @Test
    @DisplayName("entrega das habilidades prontas a um jogo antigo: uma versão e um aviso")
    void entregaDeConteudoPronto() {
        // Jogo antigo: ainda sem uma das classes prontas
        Long tenart = jdbc.queryForObject(
                "select id from classes_personagem where jogo_id = ? and nome = 'Tenart'", Long.class, jogo.getId());
        for (String tabela : List.of("classe_bonus", "classe_aptidao_bonus", "classe_equipamentos_iniciais")) {
            jdbc.update("delete from " + tabela + " where classe_id = ?", tenart);
        }
        for (String tabela : List.of("classe_pontos_config", "classe_vantagem_predefinida")) {
            jdbc.update("delete from " + tabela + " where classe_personagem_id = ?", tenart);
        }
        jdbc.update("delete from classes_personagem where id = ?", tenart);
        int quantas = jdbc.queryForObject("select count(*) from habilidade_config where jogo_id = ?", Integer.class,
                jogo.getId());
        jdbc.update("update habilidade_config set evolui_de_id = null where jogo_id = ?", jogo.getId());
        jdbc.update("delete from habilidade_config where jogo_id = ?", jogo.getId());
        jdbc.update("update jogos set habilidades_prontas_em = null, classes_raciais_prontas_em = null where id = ?",
                jogo.getId());
        long antes = versao();

        assertThat(conteudoPronto.entregarClasses(jogo.getId())).isPositive();
        // Só a classe que faltava recebe: as outras já estavam no jogo
        assertThat(jdbc.queryForObject("select count(*) from habilidade_config where jogo_id = ?", Integer.class,
                jogo.getId())).isPositive().isLessThan(quantas);

        assertThat(versao()).isEqualTo(antes + 1);
        assertThat(enviados()).containsExactly("regras [dono, mestre, outro]");
        assertThat(conteudoPronto.entregarClasses(jogo.getId())).isZero();
        assertThat(versao()).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("habilidades em lote: só o que é guardado no jogo soma a versão, uma por pedido")
    void habilidadesEmLote() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId())));
        String url = "/api/v1/fichas/{f}/habilidades/lote";
        long antes = versao();

        pedir(mestre, post(url, npc).content(("{\"habilidadeConfigIds\":[%d],\"soEstas\":true,\"proprias\":"
                + "[{\"nome\":\"Só dele\",\"guardarNoJogo\":false}]}").formatted(umId("habilidade_config"))));
        assertThat(versao()).isEqualTo(antes);
        assertThat(enviados()).singleElement().asString().startsWith("ficha").contains("habilidade");

        String corpo = pedir(mestre, post(url, npc).content("{\"habilidadeConfigIds\":[],\"soEstas\":false,"
                + "\"proprias\":[{\"nome\":\"Zz um\",\"guardarNoJogo\":true},"
                + "{\"nome\":\"Zz dois\",\"guardarNoJogo\":true}]}"));
        assertThat(corpo).contains("Só dele", "Zz um", "Zz dois");
        assertThat(versao()).isEqualTo(antes + 1);
        assertThat(enviados()).contains("regras [dono, mestre, outro] O Mestre mudou as regras do jogo")
                .anyMatch(e -> e.startsWith("ficha") && e.endsWith("O Mestre pôs 2 habilidades"));

        pedir(mestre, post(url, npc).content("{\"habilidadeConfigIds\":[],\"soEstas\":false,\"proprias\":[]}"));
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("aptidão com condições: criar, trocar e limpar somam uma versão cada")
    void aptidaoComCondicoes() throws Exception {
        String condicao = "[{\"grupo\":0,\"tipo\":\"NIVEL\",\"valorMinimo\":%d}]";
        Long id = novo("aptidoes", "\"nome\":\"Zz\",\"tipoAptidaoId\":%d,\"requisitos\":%s"
                .formatted(umId("tipo_aptidao"), condicao.formatted(2)));
        grava(put(API + "aptidoes/{id}", id).content("{\"requisitos\":" + condicao.formatted(3) + "}"));
        grava(put(API + "aptidoes/{id}", id).content("{\"requisitos\":[]}"));
    }

    @Test
    @DisplayName("sub-registros de classe, raça, vantagem e item")
    void subRegistros() throws Exception {
        Long classe = novo("classes", "\"nome\":\"Zz\"");
        Long raca = novo("racas", "\"nome\":\"Zz\"");
        Long vantagem = novo("vantagens",
                "\"nome\":\"Zz\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"tipoVantagem\":\"VANTAGEM\"");
        Long requisito = novo("vantagens",
                "\"nome\":\"Yy\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"tipoVantagem\":\"VANTAGEM\"");
        Long item = umId("item_configs");

        Long moeda = umId("moedas_config");
        String dinheiro = "{\"itens\":[{\"moedaId\":%d,\"quantidade\":3}]}".formatted(moeda);
        grava(put(API + "classes/{c}/dinheiro-inicial", classe).content(dinheiro));
        grava(put(API + "racas/{r}/dinheiro-inicial", raca).content(dinheiro));

        Long vinculo = cria(post(API + "classes/{c}/bonus", classe)
                .content("{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(umId("bonus_config"))));
        grava(put(API + "classes/{c}/bonus/{v}", classe, vinculo).content("{\"valorPorNivel\":2}"));
        grava(delete(API + "classes/{c}/bonus/{v}", classe, vinculo));
        vinculo = cria(post(API + "classes/{c}/aptidao-bonus", classe)
                .content("{\"aptidaoId\":%d,\"bonus\":1}".formatted(umId("aptidao_config"))));
        grava(put(API + "classes/{c}/aptidao-bonus/{v}", classe, vinculo).content("{\"bonus\":2}"));
        grava(delete(API + "classes/{c}/aptidao-bonus/{v}", classe, vinculo));
        vinculo = cria(post(API + "classes/{c}/equipamentos-iniciais", classe)
                .content("{\"itemConfigId\":%d,\"obrigatorio\":true}".formatted(item)));
        grava(put(API + "classes/{c}/equipamentos-iniciais/{v}", classe, vinculo).content("{\"quantidade\":2}"));
        grava(delete(API + "classes/{c}/equipamentos-iniciais/{v}", classe, vinculo));

        vinculo = cria(post(API + "racas/{r}/equipamentos-iniciais", raca)
                .content("{\"itemConfigId\":%d,\"obrigatorio\":true}".formatted(item)));
        grava(put(API + "racas/{r}/equipamentos-iniciais/{v}", raca, vinculo).content("{\"quantidade\":2}"));
        grava(delete(API + "racas/{r}/equipamentos-iniciais/{v}", raca, vinculo));

        for (String[] dono : new String[][]{{"classes", "" + classe}, {"racas", "" + raca}}) {
            String base = API + dono[0] + "/" + dono[1];
            Long pontos = cria(post(base + "/pontos-config")
                    .content("{\"nivel\":1,\"pontosAtributo\":1,\"pontosVantagem\":1}"));
            grava(put(base + "/pontos-config/{v}", pontos)
                    .content("{\"nivel\":1,\"pontosAtributo\":2,\"pontosVantagem\":1}"));
            grava(delete(base + "/pontos-config/{v}", pontos));
            Long predefinida = cria(post(base + "/vantagens-predefinidas")
                    .content("{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(vantagem)));
            grava(delete(base + "/vantagens-predefinidas/{v}", predefinida));
        }

        grava(put(API + "racas/{r}/aparencia", raca).content("{\"alturaMax\":200}"));
        vinculo = cria(post(API + "racas/{r}/bonus-atributos", raca)
                .content("{\"atributoId\":%d,\"bonus\":1}".formatted(umId("atributo_config"))));
        grava(put(API + "racas/{r}/bonus-atributos/{v}", raca, vinculo).content("{\"bonus\":2}"));
        grava(delete(API + "racas/{r}/bonus-atributos/{v}", raca, vinculo));
        vinculo = cria(post(API + "racas/{r}/classes-permitidas", raca)
                .content("{\"classeId\":%d}".formatted(classe)));
        grava(delete(API + "racas/{r}/classes-permitidas/{v}", raca, vinculo));

        vinculo = cria(post(API + "vantagens/{v}/prerequisitos", vantagem)
                .content("{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d,\"nivelMinimo\":1}".formatted(requisito)));
        grava(delete(API + "vantagens/{v}/prerequisitos/{p}", vantagem, vinculo));

        String efeitos = "/api/v1/jogos/%d/configuracoes/vantagens/%d/efeitos".formatted(jogo.getId(), vantagem);
        vinculo = cria(post(efeitos).content("{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":1}"));
        grava(delete(efeitos + "/{e}", vinculo));

        String efeitoDeItem = "{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":%d}";
        vinculo = cria(post(API + "itens/{i}/efeitos", item).content(efeitoDeItem.formatted(1)));
        grava(put(API + "itens/{i}/efeitos/{e}", item, vinculo).content(efeitoDeItem.formatted(2)));
        grava(delete(API + "itens/{i}/efeitos/{e}", item, vinculo));
        vinculo = cria(post(API + "itens/{i}/requisitos", item).content("{\"tipo\":\"NIVEL\",\"valorMinimo\":2}"));
        grava(put(API + "itens/{i}/requisitos/{v}", item, vinculo).content("{\"tipo\":\"NIVEL\",\"valorMinimo\":3}"));
        grava(delete(API + "itens/{i}/requisitos/{v}", item, vinculo));
    }

    @Test
    @DisplayName("item criado já com efeitos e requisitos: um pedido, uma versão")
    void itemCompleto() throws Exception {
        novo("itens", ("\"nome\":\"Zz\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1,\"ordemExibicao\":90,"
                + "\"efeitos\":[{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":1},{\"tipoEfeito\":\"BONUS_VIDA\",\"valorFixo\":2}],"
                + "\"requisitos\":[{\"tipo\":\"NIVEL\",\"valorMinimo\":2}]")
                .formatted(umId("raridade_item_configs"), umId("tipo_item_configs")));
    }

    @Test
    @DisplayName("moedas padrão: um pedido, uma versão")
    void moedasPadrao() throws Exception {
        // A do preço do catálogo só sai quando for a última
        for (Long id : jdbc.queryForList("select id from moedas_config where jogo_id = ? and deleted_at is null "
                + "order by preco_catalogo, id", Long.class, jogo.getId())) {
            grava(delete(API + "moedas/{id}", id));
        }
        grava(post(API + "moedas/padrao?jogoId={j}", jogo.getId()));
    }

    @Test
    @DisplayName("excluir atributo, que leva junto as linhas das dificuldades de NPC")
    void excluirAtributo() throws Exception {
        grava(delete(API + "atributos/{id}", jdbc.queryForObject(
                "select id from atributo_config where jogo_id = ? and abreviacao = 'AST'", Long.class, jogo.getId())));
    }

    @Test
    @DisplayName("reordenar e importar")
    void reordenarEImportar() throws Exception {
        grava(put(API + "atributos/reordenar?jogoId={j}", jogo.getId())
                .content("{\"itens\":[{\"id\":%d,\"ordemExibicao\":1}]}".formatted(umId("atributo_config"))));

        String exportado = pedir(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()));
        long antes = versao();
        pedir(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId()).content(exportado));
        assertThat(versao()).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("exigir o renascimento da descrição soma uma versão por pedido")
    void exigirRenascimento() throws Exception {
        String vantagem = "\"nome\":\"%s\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,"
                + "\"tipoVantagem\":\"VANTAGEM\",\"descricao\":\"Requer 1 Renascimento.\"";
        Long uma = novo("vantagens", vantagem.formatted("Zz"));
        Long outra = novo("vantagens", vantagem.formatted("Yy"));
        grava(post("/api/v1/jogos/{j}/regras/renascimento/vantagens", jogo.getId())
                .content("{\"simular\":false,\"vantagemIds\":[%d,%d]}".formatted(uma, outra)));
    }

    @Test
    @DisplayName("faixas de carga")
    void faixasDeCarga() throws Exception {
        grava(put("/api/v1/jogos/{j}/regras/faixas-carga", jogo.getId())
                .content("{\"faixas\":[{\"aPartirDe\":150,\"penalidades\":[{\"alvo\":\"VIDA\",\"valor\":1}]}]}"));
    }

    @Test
    @DisplayName("pôr e tirar imagem de raça e de item, e excluir os que têm imagem")
    void imagens() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};
        for (var cadastro : java.util.Map.of("racas", umId("racas"), "itens", umId("item_configs")).entrySet()) {
            String url = API + cadastro.getKey() + "/{id}/imagem";
            var enviar = multipart(url, cadastro.getValue())
                    .file(new org.springframework.mock.web.MockMultipartFile("arquivo", "a.png", "image/png", png));
            grava(enviar);
            grava(delete(url, cadastro.getValue()));
            grava(enviar);
        }
        Long raca = novo("racas", "\"nome\":\"Zz\"");
        grava(multipart(API + "racas/{id}/imagem", raca)
                .file(new org.springframework.mock.web.MockMultipartFile("arquivo", "a.png", "image/png", png)));
        grava(delete(API + "racas/{id}", raca));
        Long item = novo("itens", "\"nome\":\"Zz\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1,\"ordemExibicao\":90"
                .formatted(umId("raridade_item_configs"), umId("tipo_item_configs")));
        grava(delete(API + "itens/{id}", item));
    }

    @Test
    @DisplayName("mudar só as tags de item e de habilidade")
    void soAsTags() throws Exception {
        grava(put(API + "itens/{id}", umId("item_configs")).content("{\"tags\":[\"nova\"]}"));
        String habilidades = "/api/jogos/" + jogo.getId() + "/config/habilidades";
        Long habilidade = cria(post(habilidades).content("{\"nome\":\"Zz\",\"ordemExibicao\":90}"));
        grava(put(habilidades + "/{id}", habilidade).content("{\"tags\":[\"nova\"]}"));
    }

    @Test
    @DisplayName("ligar e desligar partes avisa; repetir o que já está não avisa")
    void partesDoJogo() throws Exception {
        String corpo = "{\"partes\":{\"ESSENCIA\":false}}";
        grava(put("/api/v1/jogos/{j}/regras", jogo.getId()).content(corpo));

        long antes = versao();
        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content(corpo));
        assertThat(versao()).isEqualTo(antes);
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("trocar a escada de renascimento avisa, e voltar ao padrão também")
    void escada() throws Exception {
        String url = "/api/v1/jogos/{j}/regras/escada";
        grava(put(url, jogo.getId()).content(
                "{\"renascimento\":[{\"dadoId\":%d,\"maximo\":2}]}".formatted(umId("dado_prospeccao_config"))));
        grava(put(url, jogo.getId()).content("{\"voltarAoPadrao\":true}"));
        for (String campo : List.of("\"gloriaPorCiclo\":15", "\"gloriaParaAscender\":0",
                "\"ganhaCom20\":false", "\"perdeNoFim\":false",
                "\"renascerDadoBase\":0", "\"renascerPontosVantagem\":5", "\"renascerPontosOutros\":5", "\"renascerXpAMais\":5")) {
            grava(put(url, jogo.getId()).content("{" + campo + "}"));
        }
    }

    @Test
    @DisplayName("mudar a tabela de NPC avisa, e voltar ao padrão também")
    void tabelaDeNpc() throws Exception {
        String url = "/api/v1/jogos/{j}/regras/npc-tabela";
        grava(put(url, jogo.getId()).content(
                "{\"celulas\":[{\"renascimentos\":0,\"ascensoes\":0,\"nivel\":1,\"atributos\":8}]}"));
        grava(put(url, jogo.getId()).content("{\"voltarAoPadrao\":true}"));
    }

    @Test
    @DisplayName("cada reordenar avisa, mesmo sem tela que o chame")
    void todosOsReordenar() throws Exception {
        for (var metodo : ReordenacaoService.class.getDeclaredMethods()) {
            if (!metodo.getName().startsWith("reordenar")) {
                continue;
            }
            long antes = versao();
            ReordenacaoService.class.getMethod(metodo.getName(), Long.class, List.class)
                    .invoke(reordenacao, jogo.getId(), List.of());
            assertThat(versao()).as(metodo.getName()).isEqualTo(antes + 1);
        }
    }

    /**
     * Trava para o próximo método: gravação nova em {@code service/configuracao} precisa entrar
     * aqui e nos testes acima, com o aviso de regras.
     */
    @Test
    @DisplayName("a lista de gravações de configuração é a que os testes cobrem")
    void nenhumaGravacaoNovaSemCobertura() throws Exception {
        var busca = new ClassPathScanningCandidateComponentProvider(false);
        busca.addIncludeFilter(new AnnotationTypeFilter(Service.class));
        Set<String> gravam = new TreeSet<>();
        var classes = new ArrayList<Class<?>>(List.of(ReordenacaoService.class,
                br.com.hydroom.rpg.fichacontrolador.service.RegrasJogoService.class,
                br.com.hydroom.rpg.fichacontrolador.service.TabelaNpcService.class,
                br.com.hydroom.rpg.fichacontrolador.service.RenascimentoVantagensService.class,
                br.com.hydroom.rpg.fichacontrolador.service.RequisitosDoTextoService.class,
                br.com.hydroom.rpg.fichacontrolador.service.ImagemDeCadastroService.class,
                br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService.class));
        for (var bean : busca.findCandidateComponents(ReordenacaoService.class.getPackageName() + ".configuracao")) {
            classes.add(Class.forName(bean.getBeanClassName()));
        }
        for (Class<?> classe : classes) {
            var metodos = new ArrayList<>(Arrays.asList(classe.getDeclaredMethods()));
            for (var metodo : metodos) {
                Transactional t = metodo.getAnnotation(Transactional.class);
                if (t != null && !t.readOnly() && t.propagation() != Propagation.NOT_SUPPORTED && Modifier.isPublic(metodo.getModifiers())
                        && !metodo.isBridge() && !metodo.getName().startsWith("reordenar")) {
                    gravam.add(classe.getSimpleName() + "." + metodo.getName());
                }
            }
        }
        assertThat(gravam).containsExactlyInAnyOrder(
                "AptidaoConfiguracaoService.atualizar",
                "AptidaoConfiguracaoService.criar",
                "AtributoConfiguracaoService.criar",
                "AtributoConfiguracaoService.deletar",
                "BadalarConfigService.criar",
                "BadalarConfigService.criarPadrao",
                "ConfigExportImportService.importar",
                "ImagemDeCadastroService.por",
                "ImagemDeCadastroService.soltar",
                "ImagemDeCadastroService.tirar",
                "ImagemDeCadastroService.travar",
                "ImagemDeCadastroService.travarDoJogo",
                "RegrasJogoService.atualizar",
                "RenascimentoVantagensService.exigir",
                "RequisitosDoTextoService.exigir",
                "RegrasJogoService.importarEscada",
                "RegrasJogoService.salvarEscada",
                "RegrasJogoService.salvarFaixasDeCarga",
                "TabelaNpcService.importar",
                "TabelaNpcService.salvar",
                "BonusConfiguracaoService.criar",
                "CategoriaVantagemService.criar",
                "ClasseConfiguracaoService.mudarBonus",
                "ClasseConfiguracaoService.mudarAptidaoBonus",
                "ClasseConfiguracaoService.adicionarAptidaoBonus",
                "ClasseConfiguracaoService.adicionarBonus",
                "ClasseConfiguracaoService.criar",
                "ClasseConfiguracaoService.removerAptidaoBonus",
                "ClasseConfiguracaoService.removerBonus",
                "ClasseEquipamentoInicialService.atualizar",
                "ClasseEquipamentoInicialService.criar",
                "ClasseEquipamentoInicialService.deletar",
                "ClassePontosConfigService.atualizar",
                "ClassePontosConfigService.criar",
                "ClassePontosConfigService.deletar",
                "ClasseVantagemPreDefinidaService.criar",
                "ClasseVantagemPreDefinidaService.deletar",
                "CompanheiroModeloConfiguracaoService.criar",
                "CondicaoConfiguracaoService.criar",
                "CondicaoConfiguracaoService.criarPadrao",
                "CondicaoConfiguracaoService.atualizar",
                "CondicaoConfiguracaoService.deletar",
                "DadoProspeccaoConfiguracaoService.criar",
                "DinheiroInicialService.trocarDaClasse",
                "DinheiroInicialService.trocarDaRaca",
                "GeneroConfiguracaoService.criar",
                "HabilidadeConfigService.criar",
                "HabilidadeConfigService.criarPadrao",
                "IndoleConfiguracaoService.criar",
                "ItemConfigService.criar",
                "ItemConfigService.criarCompleto",
                "ItemConfigService.deletar",
                "KitConfigService.criar",
                "ItemEfeitoService.adicionarEfeito",
                "ItemEfeitoService.atualizarEfeito",
                "ItemEfeitoService.removerEfeito",
                "ItemRequisitoService.adicionarRequisito",
                "ItemRequisitoService.atualizarRequisito",
                "ItemRequisitoService.removerRequisito",
                "MembroCorpoConfiguracaoService.criar",
                "MoedaConfigService.atualizar",
                "MoedaConfigService.criar",
                "MoedaConfigService.criarPadrao",
                "MoedaConfigService.deletar",
                "NpcDificuldadeConfiguracaoService.criar",
                "PresencaConfiguracaoService.criar",
                "RacaConfiguracaoService.mudarBonusAtributo",
                "RacaConfiguracaoService.atualizarAparencia",
                "RacaConfiguracaoService.adicionarBonusAtributo",
                "RacaConfiguracaoService.criar",
                "RacaConfiguracaoService.deletar",
                "RacaConfiguracaoService.permitirClasse",
                "RacaConfiguracaoService.removerBonusAtributo",
                "RacaConfiguracaoService.removerClassePermitida",
                "RacaEquipamentoInicialService.atualizar",
                "RacaEquipamentoInicialService.criar",
                "RacaEquipamentoInicialService.deletar",
                "RacaPontosConfigService.atualizar",
                "RacaPontosConfigService.criar",
                "RacaPontosConfigService.deletar",
                "RacaVantagemPreDefinidaService.criar",
                "RacaVantagemPreDefinidaService.deletar",
                "RaridadeItemConfigService.criar",
                "RaridadeItemConfigService.deletar",
                "TipoAptidaoConfiguracaoService.criar",
                "TipoItemConfigService.criar",
                "TipoItemConfigService.deletar",
                "VantagemConfiguracaoService.adicionarPreRequisito",
                "VantagemConfiguracaoService.criar",
                "VantagemConfiguracaoService.removerPreRequisito",
                "VantagemEfeitoService.criar",
                "VantagemEfeitoService.deletar");
    }

    /** O que o pacote de regras lê. */
    private static final Set<String> DO_PACOTE = Set.of("AtributoConfig", "TipoAptidao", "AptidaoConfig",
            "BonusConfig", "MembroCorpoConfig", "ClassePersonagem", "ClassePontosConfig", "ClasseVantagemPreDefinida",
            "ClasseBonus", "ClasseAptidaoBonus", "Raca", "RacaBonusAtributo", "RacaClassePermitida",
            "RacaPontosConfig", "RacaVantagemPreDefinida", "NivelConfig", "PontosVantagemConfig",
            "CategoriaVantagem", "VantagemConfig", "VantagemPreRequisito", "VantagemEfeito", "GeneroConfig",
            "IndoleConfig", "PresencaConfig", "DadoProspeccaoConfig", "HabilidadeConfig", "ItemConfig",
            "ItemEfeito", "ItemRequisito", "RaridadeItemConfig", "TipoItemConfig", "MoedaConfig",
            "CondicaoConfig", "NpcDificuldadeConfig", "ClasseEquipamentoInicial", "RacaEquipamentoInicial",
            "DinheiroInicial", "RegrasJogo", "BadalarConfig");

    /** Gravam o que o pacote lê, e cada gravação soma a versão (casos acima). */
    private static final Set<String> SOMA_A_VERSAO = Set.of(
            "RegrasJogoService",
            "ConteudoProntoService",
            "InfluenciaService",
            "TabelaNpcService",
            "ReordenacaoService",
            "RenascimentoVantagensService",
            "RequisitosDoTextoService",
            "ConfigExportImportService",
            "KitConfigService",
            "KitAntigoService",
            "ItensDoPadraoService",
            "AptidaoConfiguracaoService",
            "AtributoConfiguracaoService",
            "BadalarConfigService",
            "BonusConfiguracaoService",
            "CategoriaVantagemService",
            "ClasseConfiguracaoService",
            "ClasseEquipamentoInicialService",
            "ClassePontosConfigService",
            "ClasseVantagemPreDefinidaService",
            "CompanheiroModeloConfiguracaoService",
            "CondicaoConfiguracaoService",
            "DadoProspeccaoConfiguracaoService",
            "DinheiroInicialService",
            "GeneroConfiguracaoService",
            "HabilidadeConfigService",
            "IndoleConfiguracaoService",
            "ItemConfigService",
            "ItemEfeitoService",
            "ItemRequisitoService",
            "MembroCorpoConfiguracaoService",
            "MoedaConfigService",
            "NivelConfiguracaoService",
            "NpcDificuldadeConfiguracaoService",
            "PontosVantagemService",
            "PresencaConfiguracaoService",
            "RacaConfiguracaoService",
            "RacaEquipamentoInicialService",
            "RacaPontosConfigService",
            "RacaVantagemPreDefinidaService",
            "RaridadeItemConfigService",
            "TipoAptidaoConfiguracaoService",
            "TipoItemConfigService",
            "VantagemConfiguracaoService",
            "VantagemEfeitoService");

    /** Gravam outra coisa (fichas, carteira...): do pacote, só leem. */
    private static final Set<String> SO_LE = Set.of(
            // Grava em RegrasJogo só o campo da luta, que o pacote não leva
            "RegrasConflitoService",
            "CarteiraService",
            "FichaAjusteService",
            "FichaAparenciaService",
            "FichaCondicaoService",
            "FichaHabilidadeService",
            "HabilidadeProgressaoService",
            "FichaItemService",
            "FichaService",
            "FichaVantagemService",
            "FichaXpService",
            "JogoService",
            "KitInicialService",
            "SessaoDoJogoService",
            "ProspeccaoService",
            "RenascimentoService",
            "RenascimentosAnterioresService",
            "VantagemAutoConcessaoService");

    /** Só gravam num jogo que acabou de nascer, que ninguém tem guardado. */
    private static final Set<String> SO_EM_JOGO_NOVO = Set.of("GameConfigInitializerService",
            "JogoDuplicacaoService");

    @Test
    @DisplayName("todo serviço que pode gravar o que o pacote lê está classificado")
    void nenhumServicoNovoSemClassificacao() throws Exception {
        var busca = new ClassPathScanningCandidateComponentProvider(false);
        busca.addIncludeFilter(new AnnotationTypeFilter(Service.class));
        Set<String> podem = new TreeSet<>();
        for (var bean : busca.findCandidateComponents("br.com.hydroom.rpg.fichacontrolador.service")) {
            Class<?> classe = Class.forName(bean.getBeanClassName());
            if (lerDoPacote(classe) && grava(classe)) {
                podem.add(classe.getSimpleName());
            }
        }
        Set<String> classificados = new TreeSet<>(SOMA_A_VERSAO);
        classificados.addAll(SO_LE);
        classificados.addAll(SO_EM_JOGO_NOVO);
        assertThat(podem).containsExactlyInAnyOrderElementsOf(classificados);
    }

    private static boolean lerDoPacote(Class<?> classe) {
        for (Class<?> nivel = classe; nivel != Object.class; nivel = nivel.getSuperclass()) {
            for (var campo : nivel.getDeclaredFields()) {
                Class<?> tipo = ResolvableType.forField(campo, classe).resolve();
                if (tipo == null || !Repository.class.isAssignableFrom(tipo)) {
                    continue;
                }
                Class<?> entidade = ResolvableType.forClass(tipo).as(Repository.class).getGeneric(0).resolve();
                if (entidade != null && DO_PACOTE.contains(entidade.getSimpleName())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean grava(Class<?> classe) {
        return Arrays.stream(classe.getMethods()).anyMatch(metodo -> {
            Transactional t = metodo.getAnnotation(Transactional.class);
            if (t == null) {
                t = classe.getAnnotation(Transactional.class);
            }
            return t != null && !t.readOnly() && !metodo.isBridge() && metodo.getDeclaringClass() != Object.class;
        });
    }

    @Test
    @DisplayName("o que o item dá só naquele exemplar é da ficha: não soma versão das regras")
    void dadivaDoExemplar() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId())));
        Long raridade = umId("raridade_item_configs");
        Long item = id(mestre, post("/api/v1/fichas/{f}/itens/customizado", npc)
                .content("{\"nome\":\"Amuleto\",\"raridadeId\":%d,\"peso\":1}".formatted(raridade)));
        String url = "/api/v1/fichas/{f}/itens/{i}/dadivas";
        String corpo = "{\"tipo\":\"DA_HABILIDADE\",\"habilidadeNome\":\"Punho\"}";
        enviados();
        long antes = versao();

        Long dadiva = id(mestre, post(url, npc, item).content(corpo));
        pedir(mestre, put(url + "/{d}", npc, item, dadiva).content(corpo));
        pedir(mestre, delete(url + "/{d}", npc, item, dadiva));

        assertThat(versao()).isEqualTo(antes);
        assertThat(enviados()).isNotEmpty().allMatch(e -> e.startsWith("ficha"));
    }
}
