package br.com.hydroom.rpg.fichacontrolador.controller;

import java.util.Map;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** BE-33: id citado no corpo do pedido tem de ser de um registro do mesmo jogo. Dois jogos, dois Mestres. */
@DisplayName("Registro citado no corpo do pedido é do mesmo jogo")
class CitadoEDoMesmoJogoIntegrationTest extends ContratoMvcTestBase {

    private static final String CONFIG = "/api/v1/configuracoes";

    private Jogo outroJogo;
    private final List<String> erros = new ArrayList<>();

    @BeforeEach
    void montarOutroJogo() {
        outroJogo = criarJogo(criarUsuario("Outro Mestre", "MESTRE"), "Outro jogo " + UUID.randomUUID());
    }

    @Test
    @DisplayName("Configuração: id de outro jogo dá 404 e não liga; id do próprio jogo funciona")
    void configuracao() throws Exception {
        Long j = jogo.getId();
        Long vantagem = criarVantagem("Alvo", "VANTAGEM");
        Long classe = criarEObterId(CONFIG + "/classes", "{\"jogoId\":%d,\"nome\":\"Nova\"}".formatted(j));
        Long raca = criarEObterId(CONFIG + "/racas", "{\"jogoId\":%d,\"nome\":\"Nova\"}".formatted(j));

        String vant = "{\"jogoId\":" + j + ",\"nome\":\"V1\",\"nivelMaximo\":1,\"formulaCusto\":\"1\",\"categoriaVantagemId\":%d}";
        caso("POST", CONFIG + "/vantagens", vant, CategoriaVantagem.class, "VantagemConfig r WHERE r.categoriaVantagem.id");
        caso("PUT", CONFIG + "/vantagens/" + vantagem, "{\"descricao\":\"mudou\",\"categoriaVantagemId\":%d}",
                CategoriaVantagem.class, "VantagemConfig r WHERE r.id = " + vantagem + " AND r.categoriaVantagem.id");

        caso("POST", CONFIG + "/aptidoes", "{\"jogoId\":" + j + ",\"nome\":\"Apt nova\",\"tipoAptidaoId\":%d}",
                TipoAptidao.class, "AptidaoConfig r WHERE r.nome = 'Apt nova' AND r.tipoAptidao.id");
        Long aptidao = primeiro(AptidaoConfig.class, jogo);
        caso("PUT", CONFIG + "/aptidoes/" + aptidao, "{\"descricao\":\"mudou\",\"tipoAptidaoId\":%d}",
                TipoAptidao.class, "AptidaoConfig r WHERE r.descricao = 'mudou' AND r.tipoAptidao.id");

        Long raridade = primeiro(RaridadeItemConfig.class, jogo);
        Long tipo = primeiro(TipoItemConfig.class, jogo);
        String item = "{\"jogoId\":" + j + ",\"nome\":\"%s\",\"raridadeId\":%s,\"tipoId\":%s,\"peso\":1,\"nivelMinimo\":1,\"ordemExibicao\":99}";
        caso("POST", CONFIG + "/itens", item.formatted("I1", "%d", tipo), RaridadeItemConfig.class,
                "ItemConfig r WHERE r.nome = 'I1' AND r.raridade.id");
        caso("POST", CONFIG + "/itens", item.formatted("I2", raridade, "%d"), TipoItemConfig.class,
                "ItemConfig r WHERE r.nome = 'I2' AND r.tipo.id");
        Long itemId = primeiro(ItemConfig.class, jogo);
        caso("PUT", CONFIG + "/itens/" + itemId, "{\"raridadeId\":%d}", RaridadeItemConfig.class,
                "ItemConfig r WHERE r.id = " + itemId + " AND r.raridade.id");
        caso("PUT", CONFIG + "/itens/" + itemId, "{\"tipoId\":%d}", TipoItemConfig.class,
                "ItemConfig r WHERE r.id = " + itemId + " AND r.tipo.id");

        String npc = "{\"jogoId\":" + j + ",\"nome\":\"Chefe\",\"foco\":\"FISICO\",\"ordemExibicao\":1,"
                + "\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":1}]}";
        caso("POST", CONFIG + "/npc-dificuldades", npc, AtributoConfig.class,
                "NpcDificuldadeAtributo r WHERE r.atributoConfig.id");
        Long dificuldade = primeiro(NpcDificuldadeConfig.class, jogo);
        caso("PUT", CONFIG + "/npc-dificuldades/" + dificuldade, "{\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":2}]}",
                AtributoConfig.class, "NpcDificuldadeAtributo r WHERE r.valorBase = 2 AND r.atributoConfig.id");

        String efeitos = "/api/v1/jogos/" + j + "/configuracoes/vantagens/" + vantagem + "/efeitos";
        String porNivel = "\"valorPorNivel\":1}";
        caso("POST", efeitos, "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d," + porNivel,
                AtributoConfig.class, "VantagemEfeito r WHERE r.atributoAlvo.id");
        caso("POST", efeitos, "{\"tipoEfeito\":\"BONUS_APTIDAO\",\"aptidaoAlvoId\":%d," + porNivel,
                AptidaoConfig.class, "VantagemEfeito r WHERE r.aptidaoAlvo.id");
        caso("POST", efeitos, "{\"tipoEfeito\":\"BONUS_DERIVADO\",\"bonusAlvoId\":%d," + porNivel,
                BonusConfig.class, "VantagemEfeito r WHERE r.bonusAlvo.id");
        caso("POST", efeitos, "{\"tipoEfeito\":\"BONUS_VIDA_MEMBRO\",\"membroAlvoId\":%d," + porNivel,
                MembroCorpoConfig.class, "VantagemEfeito r WHERE r.membroAlvo.id");

        String itemEfeitos = CONFIG + "/itens/" + itemId + "/efeitos";
        caso("POST", itemEfeitos, "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d,\"valorFixo\":7}",
                AtributoConfig.class, "ItemEfeito r WHERE r.valorFixo = 7 AND r.atributoAlvo.id");
        caso("POST", itemEfeitos, "{\"tipoEfeito\":\"BONUS_APTIDAO\",\"aptidaoAlvoId\":%d,\"valorFixo\":7}",
                AptidaoConfig.class, "ItemEfeito r WHERE r.valorFixo = 7 AND r.aptidaoAlvo.id");
        caso("POST", itemEfeitos, "{\"tipoEfeito\":\"BONUS_DERIVADO\",\"bonusAlvoId\":%d,\"valorFixo\":7}",
                BonusConfig.class, "ItemEfeito r WHERE r.valorFixo = 7 AND r.bonusAlvo.id");
        Long efeitoItem = entityManager.createQuery("SELECT MAX(r.id) FROM ItemEfeito r", Long.class).getSingleResult();
        caso("PUT", itemEfeitos + "/" + efeitoItem, "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d,\"valorFixo\":8}",
                AtributoConfig.class, "ItemEfeito r WHERE r.valorFixo = 8 AND r.atributoAlvo.id");

        Long exigente = criarEObterId(CONFIG + "/aptidoes", "{\"jogoId\":%d,\"nome\":\"Exigente\",\"tipoAptidaoId\":%d}"
                .formatted(j, primeiro(TipoAptidao.class, jogo)));
        String condicao = "{\"requisitos\":[{\"grupo\":0,%s}]}";
        for (var alvo : List.of(
                Map.entry("\"tipo\":\"VANTAGEM\",\"requisitoId\":%d", Map.entry(VantagemConfig.class, "requisito")),
                Map.entry("\"tipo\":\"RACA\",\"racaId\":%d", Map.entry(Raca.class, "raca")),
                Map.entry("\"tipo\":\"CLASSE\",\"classeId\":%d", Map.entry(ClassePersonagem.class, "classe")),
                Map.entry("\"tipo\":\"ATRIBUTO\",\"valorMinimo\":1,\"atributoId\":%d", Map.entry(AtributoConfig.class, "atributo")),
                Map.entry("\"tipo\":\"APTIDAO\",\"valorMinimo\":1,\"aptidaoId\":%d", Map.entry(AptidaoConfig.class, "aptidao")))) {
            caso("PUT", CONFIG + "/aptidoes/" + exigente, condicao.formatted(alvo.getKey()),
                    alvo.getValue().getKey(), "AptidaoRequisito r WHERE r." + alvo.getValue().getValue() + ".id");
        }

        String pre = CONFIG + "/vantagens/" + vantagem + "/prerequisitos";
        caso("POST", pre, "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}", VantagemConfig.class,
                "VantagemPreRequisito r WHERE r.requisito.id");
        caso("POST", pre, "{\"tipo\":\"RACA\",\"racaId\":%d}", Raca.class, "VantagemPreRequisito r WHERE r.raca.id");
        caso("POST", pre, "{\"tipo\":\"CLASSE\",\"classeId\":%d}", ClassePersonagem.class,
                "VantagemPreRequisito r WHERE r.classe.id");
        caso("POST", pre, "{\"tipo\":\"ATRIBUTO\",\"atributoId\":%d,\"valorMinimo\":1}", AtributoConfig.class,
                "VantagemPreRequisito r WHERE r.atributo.id");
        caso("POST", pre, "{\"tipo\":\"APTIDAO\",\"aptidaoId\":%d,\"valorMinimo\":1}", AptidaoConfig.class,
                "VantagemPreRequisito r WHERE r.aptidao.id");

        String daClasse = CONFIG + "/classes/" + classe;
        caso("POST", daClasse + "/bonus", "{\"bonusId\":%d,\"valorPorNivel\":1}", BonusConfig.class,
                "ClasseBonus r WHERE r.bonus.id");
        caso("POST", daClasse + "/aptidao-bonus", "{\"aptidaoId\":%d,\"bonus\":1}", AptidaoConfig.class,
                "ClasseAptidaoBonus r WHERE r.aptidao.id");
        caso("POST", daClasse + "/equipamentos-iniciais", "{\"itemConfigId\":%d,\"obrigatorio\":true}",
                ItemConfig.class, "ClasseEquipamentoInicial r WHERE r.classe.id = " + classe + " AND r.itemConfig.id");
        caso("POST", daClasse + "/vantagens-predefinidas", "{\"nivel\":1,\"vantagemConfigId\":%d}",
                VantagemConfig.class, "ClasseVantagemPreDefinida r WHERE r.classePersonagem.id = " + classe
                        + " AND r.vantagemConfig.id");

        String daRaca = CONFIG + "/racas/" + raca;
        caso("POST", daRaca + "/bonus-atributos", "{\"atributoId\":%d,\"bonus\":1}", AtributoConfig.class,
                "RacaBonusAtributo r WHERE r.raca.id = " + raca + " AND r.atributo.id");
        caso("POST", daRaca + "/classes-permitidas", "{\"classeId\":%d}", ClassePersonagem.class,
                "RacaClassePermitida r WHERE r.raca.id = " + raca + " AND r.classe.id");
        caso("POST", daRaca + "/vantagens-predefinidas", "{\"nivel\":1,\"vantagemConfigId\":%d}",
                VantagemConfig.class, "RacaVantagemPreDefinida r WHERE r.raca.id = " + raca
                        + " AND r.vantagemConfig.id");

        assertThat(erros).isEmpty();
    }

    @Test
    @DisplayName("Ficha: vantagem, insólitus e prospecção de outro jogo dão 404 e nada é gravado")
    void ficha() throws Exception {
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas", "{\"jogoId\":%d,\"nome\":\"Aria\"}"
                .formatted(jogo.getId()), jogo.getId());
        String url = "/api/v1/fichas/" + ficha;
        como(mestre, put(url + "/xp").content("{\"xp\":100000}")).andExpect(status().isOk());

        Long minha = criarVantagem("Comprável", "VANTAGEM");
        Long alheia = criarVantagemEm(outroJogo, "Alheia", "VANTAGEM");
        ligar("POST", url + "/vantagens", "{\"vantagemConfigId\":%d}", minha, alheia,
                "FichaVantagem r WHERE r.ficha.id = " + ficha + " AND r.vantagemConfig.id");

        Long meuDom = criarVantagem("Dom", "INSOLITUS");
        Long domAlheio = criarVantagemEm(outroJogo, "Dom alheio", "INSOLITUS");
        ligar("POST", url + "/vantagens/insolitus/%d", "", meuDom, domAlheio,
                "FichaVantagem r WHERE r.ficha.id = " + ficha + " AND r.vantagemConfig.id");

        caso("POST", url + "/prospeccao/conceder", "{\"dadoProspeccaoConfigId\":%d,\"quantidade\":1}",
                DadoProspeccaoConfig.class, "FichaProspeccao r WHERE r.ficha.id = " + ficha
                        + " AND r.quantidade > 0 AND r.dadoProspeccaoConfig.id");

        assertThat(erros).isEmpty();
    }

    @Test
    @DisplayName("Efeito só sai pelo endereço da vantagem dele")
    void efeitoDeOutraVantagem() throws Exception {
        Long dona = criarVantagem("Dona", "VANTAGEM");
        Long vizinha = criarVantagem("Vizinha", "VANTAGEM");
        String efeitos = "/api/v1/jogos/" + jogo.getId() + "/configuracoes/vantagens/%d/efeitos";
        Long efeito = criarEObterId(efeitos.formatted(dona), "{\"tipoEfeito\":\"BONUS_VIDA\",\"valorPorNivel\":1}");

        como(mestre, delete(efeitos.formatted(vizinha) + "/" + efeito)).andExpect(status().isNotFound());
        assertThat(contar("VantagemEfeito r WHERE r.id", efeito)).isEqualTo(1);
        como(mestre, delete(efeitos.formatted(dona) + "/" + efeito)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Ficha para um jogador: só participante aprovado; NPC e ficha própria como antes")
    void donoDaFicha() throws Exception {
        String url = "/api/v1/jogos/{j}/fichas";
        String corpo = "{\"jogoId\":%d,\"nome\":\"%s\",\"jogadorId\":%d,\"isNpc\":%b}";
        Long j = jogo.getId();

        for (StatusParticipante situacao : Arrays.asList(null, StatusParticipante.PENDENTE,
                StatusParticipante.BANIDO, StatusParticipante.REJEITADO)) {
            Usuario quem = criarUsuario("De fora", "JOGADOR");
            if (situacao != null) participar(jogo, quem, RoleJogo.JOGADOR, situacao);
            como(mestre, post(url, j).content(corpo.formatted(j, "Recusada", quem.getId(), false)))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string(containsString(
                            "Jogador " + quem.getId() + " não é participante aprovado do jogo.")));
        }
        assertThat(contar("Ficha r WHERE r.jogo.id", j)).isZero();

        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        for (Usuario quem : List.of(jogador, mestre)) {
            como(mestre, post(url, j).content(corpo.formatted(j, "De " + quem.getNome(), quem.getId(), false)))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.jogadorId").value(quem.getId()));
        }
        como(mestre, post(url, j).content("{\"jogoId\":%d,\"nome\":\"Sem jogador\"}".formatted(j)))
                .andExpect(status().isCreated());

        Long alheio = criarUsuario("Alheio", "JOGADOR").getId();
        como(mestre, post(url, j).content(corpo.formatted(j, "Npc", alheio, true))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.jogadorId").doesNotExist());
        como(jogador, post(url, j).content(corpo.formatted(j, "Minha", alheio, false))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.jogadorId").value(jogador.getId()));
    }

    // ==================== APOIO ====================

    /** O citado é o primeiro registro do tipo em cada jogo. Em pré-requisito de vantagem, serve o padrão. */
    private void caso(String metodo, String url, String corpo, Class<?> citado, String ligacao) throws Exception {
        ligar(metodo, url, corpo, primeiro(citado, jogo), primeiro(citado, outroJogo), ligacao);
    }

    private void ligar(String metodo, String url, String corpo, Long meu, Long alheio, String ligacao) throws Exception {
        String nome = metodo + " " + url + " " + corpo;
        // Antes e depois: os dados padrão do outro jogo já têm ligações próprias
        long antes = contar(ligacao, alheio);
        int codigo = enviar(metodo, url, corpo, alheio);
        if (codigo != 404 || contar(ligacao, alheio) != antes) erros.add(nome + " -> alheio: " + codigo);
        codigo = enviar(metodo, url, corpo, meu);
        if (codigo >= 300 || contar(ligacao, meu) == 0) erros.add(nome + " -> próprio: " + codigo);
    }

    private int enviar(String metodo, String url, String corpo, Long id) throws Exception {
        return como(mestre, request(HttpMethod.valueOf(metodo), url.replace("%d", id.toString()))
                .content(corpo.replace("%d", id.toString()))).andReturn().getResponse().getStatus();
    }

    private long contar(String ligacao, Long id) {
        sincronizar();
        return entityManager.createQuery("SELECT COUNT(r) FROM " + ligacao + " = :id", Long.class)
                .setParameter("id", id).getSingleResult();
    }

    private Long criarVantagem(String nome, String tipo) throws Exception {
        return criarEObterId(CONFIG + "/vantagens", ("{\"jogoId\":%d,\"nome\":\"%s\",\"nivelMaximo\":1,"
                + "\"formulaCusto\":\"1\",\"tipoVantagem\":\"%s\"}").formatted(jogo.getId(), nome, tipo));
    }

    private Long criarVantagemEm(Jogo alvo, String nome, String tipo) {
        VantagemConfig vantagem = VantagemConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, alvo.getId())).nome(nome).nivelMaximo(1)
                .formulaCusto("1").ordemExibicao(900).tipoVantagem(
                        br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem.valueOf(tipo))
                .build();
        entityManager.persist(vantagem);
        sincronizar();
        return vantagem.getId();
    }

    private Long primeiro(Class<?> tipo, Jogo dono) {
        String sql = "SELECT r.id FROM " + tipo.getSimpleName() + " r WHERE r.jogo.id = :jogo ORDER BY r.id";
        List<Long> ids = entityManager.createQuery(sql, Long.class).setParameter("jogo", dono.getId())
                .setMaxResults(1).getResultList();
        if (ids.isEmpty() && tipo == NpcDificuldadeConfig.class) {
            NpcDificuldadeConfig novo = NpcDificuldadeConfig.builder()
                    .jogo(entityManager.getReference(Jogo.class, dono.getId())).nome("Capanga")
                    .foco(br.com.hydroom.rpg.fichacontrolador.model.FocoNpc.FISICO).ordemExibicao(9).build();
            entityManager.persist(novo);
            sincronizar();
            return novo.getId();
        }
        return ids.getFirst();
    }
}
