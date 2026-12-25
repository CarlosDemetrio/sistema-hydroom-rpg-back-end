package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.service.ReordenacaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Service;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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

    private long versao() {
        return jdbc.queryForObject("select versao_regras from jogos where id = ?", Long.class, jogo.getId());
    }

    /** Um pedido, uma versão a mais e um aviso para todos. */
    private String grava(MockHttpServletRequestBuilder pedido) throws Exception {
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
                comJogo(nomeado + ",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1"
                        .formatted(umId("raridade_item_configs"), umId("tipo_item_configs"))), ordem);
        criarAtualizarExcluir(API + "moedas", comJogo("\"nome\":\"Zz\",\"cor\":\"#000000\""), "{\"relacao\":5}");
        criarAtualizarExcluir(API + "npc-dificuldades", comJogo(nomeado + ",\"foco\":\"FISICO\""), ordem);

        criarAtualizarExcluir(API + "condicoes",
                comJogo(nomeado + ",\"cor\":\"#000000\",\"duracaoTipo\":\"ATE_RETIRAR\""), ordem);
        // Só há o que criar (e avisar) se faltar alguma do padrão
        grava(delete(API + "condicoes/{id}", umId("condicoes_config")));
        grava(post("/api/v1/jogos/" + jogo.getId() + "/configuracoes/condicoes/padrao"));
        String doJogo = "/api/jogos/" + jogo.getId() + "/config/";
        criarAtualizarExcluir(doJogo + "categorias-vantagem", comJogo(nomeado), ordem);
        criarAtualizarExcluir(doJogo + "pontos-vantagem", comJogo("\"nivel\":90,\"pontosGanhos\":1"),
                "{\"pontosGanhos\":2}");
        criarAtualizarExcluir(doJogo + "habilidades", "{\"nome\":\"Zz\",\"ordemExibicao\":90}", ordem);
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
        grava(delete(API + "classes/{c}/bonus/{v}", classe, vinculo));
        vinculo = cria(post(API + "classes/{c}/aptidao-bonus", classe)
                .content("{\"aptidaoId\":%d,\"bonus\":1}".formatted(umId("aptidao_config"))));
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
        grava(delete(API + "itens/{i}/requisitos/{v}", item, vinculo));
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
        for (var bean : busca.findCandidateComponents(ReordenacaoService.class.getPackageName() + ".configuracao")) {
            Class<?> classe = Class.forName(bean.getBeanClassName());
            var metodos = new ArrayList<>(Arrays.asList(classe.getDeclaredMethods()));
            for (var metodo : metodos) {
                Transactional t = metodo.getAnnotation(Transactional.class);
                if (t != null && !t.readOnly() && Modifier.isPublic(metodo.getModifiers())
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
                "BonusConfiguracaoService.criar",
                "CategoriaVantagemService.criar",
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
                "CondicaoConfiguracaoService.criar",
                "CondicaoConfiguracaoService.criarPadrao",
                "CondicaoConfiguracaoService.atualizar",
                "CondicaoConfiguracaoService.deletar",
                "DadoProspeccaoConfiguracaoService.criar",
                "DinheiroInicialService.trocarDaClasse",
                "DinheiroInicialService.trocarDaRaca",
                "GeneroConfiguracaoService.criar",
                "HabilidadeConfigService.criar",
                "IndoleConfiguracaoService.criar",
                "ItemConfigService.criar",
                "ItemConfigService.deletar",
                "ItemEfeitoService.adicionarEfeito",
                "ItemEfeitoService.atualizarEfeito",
                "ItemEfeitoService.removerEfeito",
                "ItemRequisitoService.adicionarRequisito",
                "ItemRequisitoService.removerRequisito",
                "MembroCorpoConfiguracaoService.criar",
                "MoedaConfigService.atualizar",
                "MoedaConfigService.criar",
                "MoedaConfigService.criarPadrao",
                "MoedaConfigService.deletar",
                "NpcDificuldadeConfiguracaoService.criar",
                "PresencaConfiguracaoService.criar",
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
}
