package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 - Configuração alterada ou excluída")
class ConfiguracaoEmUsoIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    private String url(String recurso) {
        return recurso.equals("categorias-vantagem")
                ? "/api/jogos/%d/config/categorias-vantagem".formatted(jogo.getId())
                : API + recurso;
    }

    private Long criar(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(url(recurso)).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long sub(String url, String corpo, Object... vars) throws Exception {
        var resposta = como(mestre, post(API + url, vars).content(corpo)).andExpect(status().is2xxSuccessful());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private ResultActions lista(String recurso) throws Exception {
        return como(mestre, get(url(recurso)).param("jogoId", jogo.getId().toString())).andExpect(status().isOk());
    }

    private ResultActions excluir(String recurso, Long id) throws Exception {
        return como(mestre, delete(url(recurso) + "/{id}", id));
    }

    private void excluirEmUso(String recurso, Long id, String trecho) throws Exception {
        excluir(recurso, id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(trecho)));
    }

    private Long atributo(String nome, String sigla) throws Exception {
        return criar("atributos", "\"nome\":\"%s\",\"abreviacao\":\"%s\",\"ordemExibicao\":90".formatted(nome, sigla));
    }

    private Long bonus(String nome, String sigla, String formula) throws Exception {
        return criar("bonus", "\"nome\":\"%s\",\"sigla\":\"%s\",\"formulaBase\":\"%s\"".formatted(nome, sigla, formula));
    }

    private Long vantagem(String nome) throws Exception {
        return criar("vantagens",
                "\"nome\":\"%s\",\"formulaCusto\":\"2\",\"nivelMaximo\":3,\"tipoVantagem\":\"VANTAGEM\"".formatted(nome));
    }

    private Long nomeado(String recurso, String nome) throws Exception {
        return criar(recurso, "\"nome\":\"%s\",\"ordemExibicao\":90".formatted(nome));
    }

    private Long novaFicha(String extras) throws Exception {
        var resposta = como(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Aria\"%s}".formatted(jogo.getId(), extras)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    @Test
    void siglaRepetidaNaEdicaoResponde409() throws Exception {
        bonus("Bonus Teste", "BZZ", "2");
        Long id = atributo("Zelo", "ZEL");

        como(mestre, put(API + "atributos/{id}", id).content("{\"abreviacao\":\"BZZ\"}"))
                .andExpect(status().isConflict());
        como(mestre, get(API + "atributos/{id}", id)).andExpect(jsonPath("$.abreviacao").value("ZEL"));
    }

    @Test
    void siglaRepetidaNaEdicaoDeVantagemResponde409() throws Exception {
        bonus("Bonus Teste", "BZZ", "2");
        Long id = vantagem("Van BE3");
        como(mestre, put(API + "vantagens/{id}", id).content("{\"sigla\":\"BZZ\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void siglaUsadaEmFormulaNaoMudaNemSai() throws Exception {
        Long id = atributo("Zelo", "ZEL");
        bonus("Ataque Zeloso", "BZZ", "ZEL * 2");

        como(mestre, put(API + "atributos/{id}", id).content("{\"abreviacao\":\"ZZL\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Ataque Zeloso")));
        excluirEmUso("atributos", id, "Ataque Zeloso");
    }

    private void efeitoDeVantagemComFormula(Long vantagem, Long alvo, String formula) throws Exception {
        como(mestre, post("/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos", jogo.getId(), vantagem)
                .content("{\"tipoEfeito\":\"FORMULA_CUSTOMIZADA\",\"atributoAlvoId\":%d,\"formula\":\"%s\"}"
                        .formatted(alvo, formula)))
                .andExpect(status().isCreated());
    }

    private void naoTrocaNemSai(Long atributo, String... trechos) throws Exception {
        for (String trecho : trechos) {
            como(mestre, put(API + "atributos/{id}", atributo).content("{\"abreviacao\":\"ZZL\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message", containsString(trecho)));
            excluirEmUso("atributos", atributo, trecho);
        }
        como(mestre, get(API + "atributos/{id}", atributo)).andExpect(jsonPath("$.abreviacao").value("ZEL"));
    }

    @Test
    @DisplayName("BE-86: sigla citada em fórmula de efeito de vantagem não muda nem sai")
    void siglaUsadaEmEfeitoDeVantagem() throws Exception {
        Long zelo = atributo("Zelo", "ZEL");
        Long outro = atributo("Brio", "BRI");
        efeitoDeVantagemComFormula(vantagem("Van Zelosa"), outro, "zel + 1");

        naoTrocaNemSai(zelo, "fórmula de efeito das vantagens Van Zelosa");
    }

    @Test
    @DisplayName("BE-86: sigla citada em fórmula de efeito de item não muda nem sai")
    void siglaUsadaEmEfeitoDeItem() throws Exception {
        Long zelo = atributo("Zelo", "ZEL");
        Long item = primeiroId("itens");
        sub("itens/{i}/efeitos",
                "{\"tipoEfeito\":\"FORMULA_CUSTOMIZADA\",\"alvoFormula\":\"VIDA\",\"formula\":\"ZEL * 2\"}", item);

        naoTrocaNemSai(zelo, "fórmula de efeito dos itens ");
    }

    @Test
    @DisplayName("BE-86: a sigla vale inteira, e fórmula de outra sigla não segura")
    void siglaEmParteDeOutraNaoSegura() throws Exception {
        Long curta = atributo("Zê", "ZE");
        Long zelo = atributo("Zelo", "ZEL");
        efeitoDeVantagemComFormula(vantagem("Van Zelosa"), zelo, "ZEL + 1");

        excluir("atributos", curta).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("BE-86: ajuste manual do Mestre na ficha segura o atributo")
    void ajusteNaFichaImpedeExclusao() throws Exception {
        Long zelo = atributo("Zelo", "ZEL");
        Long ficha = novaFicha("");
        como(mestre, post("/api/v1/fichas/{id}/ajustes", ficha)
                .content("{\"alvo\":\"ATRIBUTO\",\"alvoConfigId\":%d,\"valor\":2,\"nome\":\"Bênção\"}".formatted(zelo)))
                .andExpect(status().isCreated());

        excluirEmUso("atributos", zelo, "1 ficha (Aria)");
    }

    @Test
    void categoriaETipoDeAptidaoEmUso() throws Exception {
        Long categoria = nomeado("categorias-vantagem", "Cat BE3");
        criar("vantagens", "\"nome\":\"Van BE3\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"tipoVantagem\":\"VANTAGEM\",\"categoriaVantagemId\":" + categoria);
        excluirEmUso("categorias-vantagem", categoria, "1 vantagem");
        lista("vantagens");

        Long tipo = nomeado("tipos-aptidao", "Tipo BE3");
        criar("aptidoes", "\"nome\":\"Apt BE3\",\"tipoAptidaoId\":" + tipo);
        excluirEmUso("tipos-aptidao", tipo, "1 aptidão");
        lista("aptidoes");
    }

    @Test
    void referenciasEntreConfiguracoesImpedemExclusao() throws Exception {
        Long atr = atributo("Zelo", "ZEL");
        Long bon = bonus("Bonus BE3", "BZZ", "2");
        Long apt = criar("aptidoes", "\"nome\":\"Apt BE3\",\"tipoAptidaoId\":" + nomeado("tipos-aptidao", "Tipo BE3"));
        Long classe = nomeado("classes", "Classe BE3");
        Long raca = nomeado("racas", "Raca BE3");
        Long van = vantagem("Van BE3");

        sub("classes/{c}/bonus", "{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(bon), classe);
        sub("classes/{c}/aptidao-bonus", "{\"aptidaoId\":%d,\"bonus\":1}".formatted(apt), classe);
        sub("classes/{c}/vantagens-predefinidas", "{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(van), classe);
        sub("racas/{r}/bonus-atributos", "{\"atributoId\":%d,\"bonus\":1}".formatted(atr), raca);
        sub("racas/{r}/classes-permitidas", "{\"classeId\":%d}".formatted(classe), raca);

        excluirEmUso("bonus", bon, "1 classe");
        excluirEmUso("aptidoes", apt, "1 classe");
        excluirEmUso("vantagens", van, "1 classe");
        excluirEmUso("atributos", atr, "1 raça");
        excluirEmUso("classes", classe, "1 raça");
    }

    @Test
    void efeitoEItemImpedemExclusaoEDificuldadeNao() throws Exception {
        Long atr = atributo("Zelo", "ZEL");
        Long membro = criar("membros-corpo", "\"nome\":\"Cauda\",\"porcentagemVida\":0.1");
        Long van = vantagem("Van BE3");
        como(mestre, post("/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos", jogo.getId(), van)
                .content("{\"tipoEfeito\":\"BONUS_VIDA_MEMBRO\",\"membroAlvoId\":%d,\"valorFixo\":1}".formatted(membro)))
                .andExpect(status().isCreated());
        criar("npc-dificuldades", ("\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"ordemExibicao\":90,"
                + "\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":5}]").formatted(atr));

        excluirEmUso("membros-corpo", membro, "1 vantagem");
        // a dificuldade de NPC não segura o atributo: as linhas saem junto
        como(mestre, delete(API + "atributos/{id}", atr)).andExpect(status().isNoContent());

        Long item = primeiroId("itens");
        Long classe = nomeado("classes", "Classe BE3");
        sub("classes/{c}/equipamentos-iniciais", "{\"itemConfigId\":%d,\"obrigatorio\":true,\"quantidade\":1}".formatted(item), classe);
        excluirEmUso("itens", item, "classe");
    }

    private Long primeiroId(String recurso) throws Exception {
        String caminho = recurso.equals("itens") ? "$.content[0].id" : "$[0].id";
        return ((Number) ler(lista(recurso), caminho)).longValue();
    }

    @Test
    void escolhaDaFichaImpedeExclusaoEDizQuantas() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long classe = nomeado("classes", "Guerreiro BE3");
        Long raca = nomeado("racas", "Raca BE3");
        Long genero = nomeado("generos", "Genero BE3");
        Long indole = nomeado("indoles", "Indole BE3");
        Long presenca = nomeado("presencas", "Presenca BE3");
        novaFicha(",\"classeId\":%d,\"racaId\":%d,\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d"
                .formatted(classe, raca, genero, indole, presenca));

        excluirEmUso("classes", classe, "1 ficha");
        excluirEmUso("racas", raca, "1 ficha");
        excluirEmUso("generos", genero, "1 ficha");
        excluirEmUso("indoles", indole, "1 ficha");
        excluirEmUso("presencas", presenca, "1 ficha");
    }

    @Test
    @DisplayName("Ficha só com registro zerado não impede; com valor distribuído impede")
    void valorDistribuidoNaFicha() throws Exception {
        Long usado = atributo("Zelo", "ZEL");
        Long livre = atributo("Brio", "BRI");
        Long ficha = novaFicha("");
        como(mestre, put("/api/v1/fichas/{id}/atributos", ficha)
                .content("[{\"atributoConfigId\":%d,\"base\":1}]".formatted(usado)))
                .andExpect(status().isOk());

        excluirEmUso("atributos", usado, "1 ficha");

        Long aptidao = criar("aptidoes", "\"nome\":\"Apt BE3\",\"tipoAptidaoId\":" + nomeado("tipos-aptidao", "Tipo BE3"));
        Long bon = bonus("Bonus BE3", "BZZ", "2");
        Long membro = criar("membros-corpo", "\"nome\":\"Cauda\",\"porcentagemVida\":0.1");
        Long dado = criar("dados-prospeccao", "\"nome\":\"D99\",\"numeroFaces\":99,\"ordemExibicao\":90");
        excluir("atributos", livre).andExpect(status().isNoContent());
        excluir("aptidoes", aptidao).andExpect(status().isNoContent());
        excluir("bonus", bon).andExpect(status().isNoContent());
        excluir("membros-corpo", membro).andExpect(status().isNoContent());
        excluir("dados-prospeccao", dado).andExpect(status().isNoContent());

        for (String parte : new String[] {"", "/resumo", "/atributos", "/aptidoes", "/estado-combate", "/prospeccao"}) {
            como(mestre, get("/api/v1/fichas/{id}" + parte, ficha)).andExpect(status().isOk());
        }
        como(mestre, put("/api/v1/fichas/{id}", ficha).content("{\"nome\":\"Aria 2\"}")).andExpect(status().isOk());
    }

    @Test
    void recadastrarItemExcluidoRestauraComOsDadosNovos() throws Exception {
        Long genero = nomeado("generos", "Neutro BE3");
        excluir("generos", genero).andExpect(status().isNoContent());
        criar("generos", "\"nome\":\"Neutro BE3\",\"descricao\":\"nova\"");
        lista("generos").andExpect(jsonPath("$[?(@.nome == 'Neutro BE3')].descricao", contains("nova")));

        Long atr = atributo("Zelo", "ZEL");
        excluir("atributos", atr).andExpect(status().isNoContent());
        atributo("Outro Nome", "ZEL");

        Long classe = nomeado("classes", "Classe BE3");
        String pontos = "{\"nivel\":2,\"pontosAtributo\":1,\"pontosVantagem\":1}";
        Long linha = sub("classes/{c}/pontos-config", pontos, classe);
        como(mestre, delete(API + "classes/{c}/pontos-config/{p}", classe, linha)).andExpect(status().isNoContent());
        sub("classes/{c}/pontos-config", pontos, classe);
        Long raca = nomeado("racas", "Raca BE3");
        Long linhaRaca = sub("racas/{r}/pontos-config", pontos, raca);
        como(mestre, delete(API + "racas/{r}/pontos-config/{p}", raca, linhaRaca)).andExpect(status().isNoContent());
        sub("racas/{r}/pontos-config", pontos, raca);

        String predefinida = "{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(vantagem("Van BE3"));
        Long daClasse = sub("classes/{c}/vantagens-predefinidas", predefinida, classe);
        como(mestre, delete(API + "classes/{c}/vantagens-predefinidas/{p}", classe, daClasse))
                .andExpect(status().isNoContent());
        sub("classes/{c}/vantagens-predefinidas", predefinida, classe);
        Long daRaca = sub("racas/{r}/vantagens-predefinidas", predefinida, raca);
        como(mestre, delete(API + "racas/{r}/vantagens-predefinidas/{p}", raca, daRaca))
                .andExpect(status().isNoContent());
        sub("racas/{r}/vantagens-predefinidas", predefinida, raca);
    }

    @Test
    void preRequisitoDeVantagemDepoisDeOutroTipoNaoDa500() throws Exception {
        Long primeira = vantagem("Primeira BE3");
        Long segunda = vantagem("Segunda BE3");
        sub("vantagens/{v}/prerequisitos", "{\"tipo\":\"NIVEL\",\"valorMinimo\":2}", segunda);
        sub("vantagens/{v}/prerequisitos", "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(segunda), primeira);
    }

    @Test
    @DisplayName("BE-23: exigir como requisito uma vantagem exclusiva de raça ou de classe")
    void exigirVantagemExclusivaDeRacaOuClasse() throws Exception {
        Long daRaca = vantagem("Da Raca BE3");
        Long daClasse = vantagem("Da Classe BE3");
        sub("vantagens/{v}/prerequisitos",
                "{\"tipo\":\"RACA\",\"racaId\":%d}".formatted(nomeado("racas", "Raca BE3")), daRaca);
        sub("vantagens/{v}/prerequisitos",
                "{\"tipo\":\"CLASSE\",\"classeId\":%d}".formatted(nomeado("classes", "Classe BE3")), daClasse);

        Long nova = vantagem("Nova BE3");
        sub("vantagens/{v}/prerequisitos", "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(daRaca), nova);
        sub("vantagens/{v}/prerequisitos", "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(daClasse), nova);
    }

    @Test
    void editarValoresDaDificuldadeDeNpc() throws Exception {
        Long a = atributo("Zelo", "ZEL");
        Long b = atributo("Brio", "BRI");
        Long c = atributo("Calma", "CAL");
        Long dificuldade = criar("npc-dificuldades", ("\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"ordemExibicao\":90,"
                + "\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":5},{\"atributoId\":%d,\"valorBase\":1}]")
                .formatted(a, b));

        como(mestre, put(API + "npc-dificuldades/{id}", dificuldade)
                .content("{\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":9},{\"atributoId\":%d,\"valorBase\":3}]}"
                        .formatted(a, c)))
                .andExpect(status().isOk());

        como(mestre, get(API + "npc-dificuldades/{id}", dificuldade))
                .andExpect(jsonPath("$.valoresAtributo[*].atributoId",
                        containsInAnyOrder(a.intValue(), c.intValue())))
                .andExpect(jsonPath("$.valoresAtributo[*].valorBase", containsInAnyOrder(9, 3)));
        como(mestre, put(API + "npc-dificuldades/{id}", dificuldade).content("{\"nome\":\"Chefao BE3\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valoresAtributo", hasSize(2)));
    }

    @Test
    void trocarSoMaiusculasDoNome() throws Exception {
        for (String recurso : new String[] {"classes", "racas", "generos", "indoles", "presencas", "tipos-aptidao"}) {
            Long id = nomeado(recurso, "minusculo be3");
            como(mestre, put(API + recurso + "/{id}", id).content("{\"nome\":\"Minusculo BE3\"}"))
                    .andExpect(status().isOk());
        }
        Long apt = criar("aptidoes", "\"nome\":\"apt be3\",\"tipoAptidaoId\":" + primeiroId("tipos-aptidao"));
        como(mestre, put(API + "aptidoes/{id}", apt).content("{\"nome\":\"Apt BE3\"}")).andExpect(status().isOk());
        Long dado = criar("dados-prospeccao", "\"nome\":\"dado be3\",\"numeroFaces\":99,\"ordemExibicao\":90");
        como(mestre, put(API + "dados-prospeccao/{id}", dado).content("{\"nome\":\"Dado BE3\"}")).andExpect(status().isOk());
    }

    @Test
    void membroRepetidoERaridadeInvalida() throws Exception {
        criar("membros-corpo", "\"nome\":\"Cauda\",\"porcentagemVida\":0.1");
        como(mestre, post(API + "membros-corpo")
                .content("{\"jogoId\":%d,\"nome\":\"cauda\",\"porcentagemVida\":0.1}".formatted(jogo.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("membro")));

        Long raridade = criar("raridades-item",
                "\"nome\":\"Rara BE3\",\"cor\":\"#112233\",\"ordemExibicao\":90,\"podeJogadorAdicionar\":false");
        como(mestre, put(API + "raridades-item/{id}", raridade)
                .content("{\"bonusAtributoMin\":5,\"bonusAtributoMax\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("BE-16: mudança que afeta o cálculo recalcula as fichas e conta no cabeçalho")
    void recalculaFichas() throws Exception {
        Long bon = bonus("Bonus BE3", "BZZ", "2");
        Long ficha = novaFicha("");

        como(mestre, put(API + "bonus/{id}", bon).content("{\"formulaBase\":\"7\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Fichas-Recalculadas", "1"));
        como(mestre, get("/api/v1/fichas/{id}/resumo", ficha))
                .andExpect(jsonPath("$.bonusTotais['Bonus BE3']").value(7));
    }

    @Test
    void tirarBonusDeAptidaoDaClasseZeraSoNasFichasDela() throws Exception {
        Long apt = criar("aptidoes", "\"nome\":\"Apt BE3\",\"tipoAptidaoId\":" + nomeado("tipos-aptidao", "Tipo BE3"));
        Long classe = nomeado("classes", "Classe BE3");
        Long vinculo = sub("classes/{c}/aptidao-bonus", "{\"aptidaoId\":%d,\"bonus\":3}".formatted(apt), classe);
        Long daClasse = novaFicha(",\"classeId\":" + classe);
        Long semClasse = novaFicha("");
        // Valor que um jogo antigo tem gravado à mão: a API não aceita mais "classe"
        sincronizar();
        entityManager.createQuery("update FichaAptidao a set a.classe = 2 "
                        + "where a.ficha.id = :ficha and a.aptidaoConfig.id = :aptidao")
                .setParameter("ficha", semClasse).setParameter("aptidao", apt)
                .executeUpdate();
        String filtro = "$[?(@.aptidaoConfigId == %d)].classe".formatted(apt);
        como(mestre, get("/api/v1/fichas/{id}/aptidoes", daClasse)).andExpect(jsonPath(filtro, contains(3)));

        como(mestre, delete(API + "classes/{c}/aptidao-bonus/{v}", classe, vinculo)).andExpect(status().isNoContent());

        como(mestre, get("/api/v1/fichas/{id}/aptidoes", daClasse)).andExpect(jsonPath(filtro, contains(0)));
        como(mestre, get("/api/v1/fichas/{id}/aptidoes", semClasse)).andExpect(jsonPath(filtro, contains(2)));
    }
}
