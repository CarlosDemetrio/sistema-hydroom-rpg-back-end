package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-64 - Requisitos para gastar pontos em aptidão")
class RequisitoDeAptidaoIntegrationTest extends ContratoMvcTestBase {

    private static final String APTIDOES = "/api/v1/configuracoes/aptidoes";
    private static final String VANTAGENS = "/api/v1/configuracoes/vantagens";

    @Autowired private VantagemConfigRepository vantagens;

    private Long tipo;
    private Long agilidade;
    private VantagemConfig maosLeves;
    private Long furtividade;
    private Long prestidigitacao;
    private Long ficha;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        tipo = id("select t.id from TipoAptidao t where t.jogo.id = :jogo order by t.id");
        agilidade = id("select a.id from AtributoConfig a where a.jogo.id = :jogo and a.abreviacao = 'AGI'");
        entityManager.createQuery("update NivelConfig n set n.pontosAptidao = 100 where n.jogo.id = :jogo")
                .setParameter("jogo", jogo.getId()).executeUpdate();
        maosLeves = vantagens.save(VantagemConfig.builder().jogo(jogo).nome("Mãos Leves").formulaCusto("0")
                .nivelMaximo(3).tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
        furtividade = aptidao("Furtividade X", "[]");
        prestidigitacao = aptidao("Prestidigitação X", "[" + exigeMaos(0) + "," + exigeAgilidade(1, 10) + ","
                + exigeAptidao(1, furtividade, 3) + "]");
        ficha = criarFicha(jogador);
    }

    // ---------- apoio ----------

    private Long id(String consulta) {
        return entityManager.createQuery(consulta, Long.class).setParameter("jogo", jogo.getId())
                .setMaxResults(1).getSingleResult();
    }

    private String exigeMaos(int grupo) {
        return "{\"grupo\":%d,\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(grupo, maosLeves.getId());
    }

    private String exigeAgilidade(int grupo, int minimo) {
        return "{\"grupo\":%d,\"tipo\":\"ATRIBUTO\",\"atributoId\":%d,\"valorMinimo\":%d}"
                .formatted(grupo, agilidade, minimo);
    }

    private String exigeAptidao(int grupo, Long aptidao, int minimo) {
        return "{\"grupo\":%d,\"tipo\":\"APTIDAO\",\"aptidaoId\":%d,\"valorMinimo\":%d}"
                .formatted(grupo, aptidao, minimo);
    }

    private ResultActions criar(String nome, String requisitos) throws Exception {
        return como(mestre, post(APTIDOES).content("{\"jogoId\":%d,\"tipoAptidaoId\":%d,\"nome\":\"%s\",\"requisitos\":%s}"
                .formatted(jogo.getId(), tipo, nome, requisitos)));
    }

    private Long aptidao(String nome, String requisitos) throws Exception {
        return ((Number) ler(criar(nome, requisitos).andExpect(status().isCreated()), "$.id")).longValue();
    }

    private ResultActions exigir(Long aptidao, String requisitos) throws Exception {
        return como(mestre, put(APTIDOES + "/{id}", aptidao).content("{\"requisitos\":" + requisitos + "}"));
    }

    private Long criarFicha(Usuario usuario) throws Exception {
        String corpo = "{\"jogoId\":%d,\"nome\":\"Heroi\",\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d}"
                .formatted(jogo.getId(),
                        id("select r.id from Raca r where r.jogo.id = :jogo and r.nome = 'Humano'"),
                        classeSemKit(),
                        id("select g.id from GeneroConfig g where g.jogo.id = :jogo order by g.id"),
                        id("select i.id from IndoleConfig i where i.jogo.id = :jogo order by i.id"),
                        id("select p.id from PresencaConfig p where p.jogo.id = :jogo order by p.id"));
        return ((Number) ler(como(usuario, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(corpo))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    /** As classes padrão têm kit com escolha, que barraria concluir a ficha. */
    private Long classeSemKit() {
        ClassePersonagem classe = ClassePersonagem.builder().jogo(jogo).nome("Sem Kit X").build();
        entityManager.persist(classe);
        return classe.getId();
    }

    private void atributo(int base, int nivel, int outros) {
        entityManager.createQuery("update FichaAtributo a set a.base = :b, a.nivel = :n, a.outros = :o "
                        + "where a.ficha.id = :ficha and a.atributoConfig.id = :atributo")
                .setParameter("b", base).setParameter("n", nivel).setParameter("o", outros)
                .setParameter("ficha", ficha).setParameter("atributo", agilidade).executeUpdate();
    }

    private void darMaosLeves() throws Exception {
        como(mestre, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(maosLeves.getId()))).andExpect(status().isCreated());
    }

    private static String pontos(Long aptidao, int base) {
        return "{\"aptidaoConfigId\":%d,\"base\":%d}".formatted(aptidao, base);
    }

    private ResultActions gastar(Usuario usuario, Long alvo, String... itens) throws Exception {
        return como(usuario, put("/api/v1/fichas/{f}/aptidoes", alvo).content("[" + String.join(",", itens) + "]"));
    }

    /**
     * A recusa marca a transação para desfazer, o que numa requisição real apaga o que já tinha ido
     * ao banco. Aqui o teste divide a transação, então devolve as bases à mão.
     */
    private void recusar(String mensagem, String... itens) throws Exception {
        List<Object[]> antes = entityManager.createQuery("select a.id, a.base from FichaAptidao a "
                        + "where a.ficha.id = :ficha", Object[].class)
                .setParameter("ficha", ficha).getResultList();
        ResultActions resultado = gastar(jogador, ficha, itens).andExpect(status().isBadRequest());
        if (mensagem != null) {
            resultado.andExpect(jsonPath("$.message").value(mensagem));
        }
        var transacao = (EntityManagerHolder) TransactionSynchronizationManager
                .getResource(entityManager.getEntityManagerFactory());
        assertThat(transacao.getEntityManager().getTransaction().getRollbackOnly()).isTrue();
        sincronizar();
        antes.forEach(linha -> entityManager.createQuery("update FichaAptidao a set a.base = :base where a.id = :id")
                .setParameter("base", linha[1]).setParameter("id", linha[0]).executeUpdate());
    }

    private static String daFicha(Long aptidao) {
        return "$[?(@.aptidaoConfigId == %d)]".formatted(aptidao);
    }

    private void baseGravada(Long aptidao, int base) throws Exception {
        como(mestre, get("/api/v1/fichas/{f}/aptidoes", ficha))
                .andExpect(jsonPath(daFicha(aptidao) + ".base").value(contains(base)));
    }

    // ---------- casos ----------

    @Test
    @DisplayName("Todos os grupos, e em cada um basta uma condição")
    void gruposEAlternativas() throws Exception {
        recusar("Prestidigitação X requer Mãos Leves; e também Agilidade 10 (você tem 0) ou Furtividade X 3 (você tem 0).", pontos(prestidigitacao, 1));
        atributo(10, 0, 0);
        recusar("Prestidigitação X requer Mãos Leves.", pontos(prestidigitacao, 1));
        darMaosLeves();
        gastar(jogador, ficha, pontos(prestidigitacao, 1)).andExpect(status().isOk());

        atributo(0, 0, 0);
        gastar(jogador, ficha, pontos(furtividade, 3)).andExpect(status().isOk());
        gastar(jogador, ficha, pontos(prestidigitacao, 2)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Atributo conta base + nível; 'outros' não ajuda")
    void atributoSomaBaseENivel() throws Exception {
        darMaosLeves();
        atributo(7, 0, 5);
        recusar("Prestidigitação X requer Agilidade 10 (você tem 7) ou Furtividade X 3 (você tem 0).", pontos(prestidigitacao, 1));
        atributo(8, 2, 0);
        gastar(jogador, ficha, pontos(prestidigitacao, 1)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Vale a ficha como fica depois do pedido inteiro")
    void pedidoInteiro() throws Exception {
        darMaosLeves();
        gastar(jogador, ficha, pontos(furtividade, 3), pontos(prestidigitacao, 1)).andExpect(status().isOk());

        recusar(null, pontos(furtividade, 0), pontos(prestidigitacao, 2));
        baseGravada(furtividade, 3);
        baseGravada(prestidigitacao, 1);
    }

    @Test
    @DisplayName("Quem perdeu a condição mantém e baixa, mas não sobe")
    void regraQueVeioDepois() throws Exception {
        Long malabares = aptidao("Malabares X", "[]");
        gastar(jogador, ficha, pontos(malabares, 4)).andExpect(status().isOk());
        exigir(malabares, "[" + exigeMaos(0) + "]").andExpect(status().isOk());

        gastar(jogador, ficha, pontos(malabares, 4)).andExpect(status().isOk());
        gastar(jogador, ficha, pontos(malabares, 3)).andExpect(status().isOk());
        recusar(null, pontos(malabares, 4));
        como(jogador, get("/api/v1/fichas/{f}/aptidoes", ficha))
                .andExpect(jsonPath(daFicha(malabares) + ".base").value(contains(3)))
                .andExpect(jsonPath(daFicha(malabares) + ".requisitos[0].alternativas[0].texto").value(contains("Mãos Leves")))
                .andExpect(jsonPath(daFicha(malabares) + ".requisitos[0].alternativas[0].atendido").value(contains(false)));
    }

    @Test
    @DisplayName("Mestre do jogo passa sempre, em ficha de jogador e em NPC; o de outro jogo não")
    void mestrePassa() throws Exception {
        gastar(mestre, ficha, pontos(prestidigitacao, 2)).andExpect(status().isOk());
        Long npc = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"nome\":\"Guarda\"}")).andExpect(status().isCreated()), "$.id")).longValue();
        gastar(mestre, npc, pontos(prestidigitacao, 2)).andExpect(status().isOk());

        var outro = criarUsuario("Outro Mestre", "MESTRE");
        criarJogo(outro, "Outro " + java.util.UUID.randomUUID());
        gastar(outro, ficha, pontos(prestidigitacao, 3)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Sorte não depende da condição; a ficha marcada salva e conclui")
    void sorteEConclusao() throws Exception {
        gastar(mestre, ficha, "{\"aptidaoConfigId\":%d,\"base\":2,\"sorte\":3}".formatted(prestidigitacao))
                .andExpect(status().isOk());
        gastar(jogador, ficha, pontos(prestidigitacao, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath(daFicha(prestidigitacao) + ".sorte").value(contains(3)));
        preencherAparencia(ficha);
        como(jogador, put("/api/v1/fichas/{f}/completar", ficha)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Ausente mantém, lista vazia limpa, alvo de outro jogo é 404 e valor faltando é 400")
    void contrato() throws Exception {
        como(mestre, put(APTIDOES + "/{id}", prestidigitacao).content("{\"descricao\":\"nova\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos.length()").value(3))
                .andExpect(jsonPath("$.requisitos[0].tipo").value("VANTAGEM"))
                .andExpect(jsonPath("$.requisitos[0].requisitoNome").value("Mãos Leves"))
                .andExpect(jsonPath("$.requisitos[0].nivelMinimo").value(1))
                .andExpect(jsonPath("$.requisitos[1].atributoAbreviacao").value("AGI"))
                .andExpect(jsonPath("$.requisitos[2].grupo").value(1));
        como(jogador, get(APTIDOES + "/{id}", prestidigitacao))
                .andExpect(jsonPath("$.requisitos.length()").value(3))
                .andExpect(jsonPath("$.requisitos[0].secreto").value(false));
        como(jogador, get("/api/v1/jogos/{j}/pacote-regras", jogo.getId()))
                .andExpect(jsonPath("$.aptidoes[?(@.id == " + prestidigitacao + ")].requisitos[*].tipo")
                        .value(contains("VANTAGEM", "ATRIBUTO", "APTIDAO")));
        exigir(prestidigitacao, "[]").andExpect(status().isOk()).andExpect(jsonPath("$.requisitos").value(empty()));

        var outro = criarJogo(mestre, "Outro " + java.util.UUID.randomUUID());
        Long deFora = entityManager.createQuery(
                        "select a.id from AtributoConfig a where a.jogo.id = :jogo order by a.id", Long.class)
                .setParameter("jogo", outro.getId()).setMaxResults(1).getSingleResult();
        exigir(prestidigitacao, "[{\"grupo\":0,\"tipo\":\"ATRIBUTO\",\"atributoId\":%d,\"valorMinimo\":1}]"
                .formatted(deFora)).andExpect(status().isNotFound());
        exigir(prestidigitacao, "[{\"grupo\":0,\"tipo\":\"ATRIBUTO\",\"atributoId\":%d}]".formatted(agilidade))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Informe o valor mínimo do atributo."));
        exigir(prestidigitacao, "[{\"grupo\":0,\"tipo\":\"VANTAGEM\"}]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Escolha a vantagem exigida."));
    }

    @Test
    @DisplayName("Exigir a si mesma, ou o que nunca se cumpre, é 409")
    void impossivel() throws Exception {
        Long a = aptidao("A X", "[]");
        Long b = aptidao("B X", "[]");
        exigir(a, "[" + exigeAptidao(0, a, 1) + "]").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Uma aptidão não pode exigir ela mesma."));
        exigir(b, "[" + exigeAptidao(0, a, 1) + "]").andExpect(status().isOk());
        exigir(a, "[" + exigeAptidao(0, b, 1) + "]").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ninguém conseguiria cumprir: para ter A X, seria preciso já ter A X."));
        exigir(a, "[" + exigeAptidao(0, b, 1) + "," + exigeAgilidade(0, 10) + "]").andExpect(status().isOk());
    }

    @Test
    @DisplayName("Pré-requisito de vantagem que fecharia o ciclo é 409")
    void cicloPeloLadoDaVantagem() throws Exception {
        como(mestre, post(VANTAGENS + "/{v}/prerequisitos", maosLeves.getId())
                .content("{\"tipo\":\"APTIDAO\",\"aptidaoId\":%d,\"valorMinimo\":1}".formatted(prestidigitacao)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("Ninguém conseguiria cumprir")));
    }

    @Test
    @DisplayName("Aptidão que pede vantagem que pede a aptidão é 409")
    void cicloPeloLadoDaAptidao() throws Exception {
        Long c = aptidao("C X", "[]");
        como(mestre, post(VANTAGENS + "/{v}/prerequisitos", maosLeves.getId())
                .content("{\"tipo\":\"APTIDAO\",\"aptidaoId\":%d,\"valorMinimo\":1}".formatted(c)))
                .andExpect(status().isCreated());
        exigir(c, "[" + exigeMaos(0) + "]").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Listar 30 aptidões com condições custa as mesmas idas que listar 5")
    void idasNaoCrescemComALista() throws Exception {
        for (int i = 0; i < 5; i++) aptidao("Idas " + i, "[" + exigeMaos(0) + "," + exigeAgilidade(1, i + 1) + "]");
        long comCinco = idasParaListar();
        for (int i = 5; i < 30; i++) aptidao("Idas " + i, "[" + exigeMaos(0) + "," + exigeAgilidade(1, i + 1) + "]");

        assertThat(idasParaListar()).isEqualTo(comCinco);
    }

    private long idasParaListar() throws Exception {
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        idas.clear();
        como(jogador, get(APTIDOES + "?jogoId={id}&nome=Idas", jogo.getId())).andExpect(status().isOk());
        return idas.getPrepareStatementCount();
    }

    @Test
    @DisplayName("Excluir o que uma aptidão exige diz onde está em uso")
    void excluirEmUso() throws Exception {
        Long classe = id("select c.id from ClassePersonagem c where c.jogo.id = :jogo order by c.id desc");
        Long raca = id("select r.id from Raca r where r.jogo.id = :jogo order by r.id desc");
        exigir(prestidigitacao, ("[" + exigeMaos(0) + "," + exigeAgilidade(1, 10) + ","
                + exigeAptidao(1, furtividade, 3)
                + ",{\"grupo\":2,\"tipo\":\"CLASSE\",\"classeId\":%d},{\"grupo\":3,\"tipo\":\"RACA\",\"racaId\":%d}]")
                .formatted(classe, raca)).andExpect(status().isOk());

        for (String url : List.of("/api/v1/configuracoes/atributos/" + agilidade,
                APTIDOES + "/" + furtividade, VANTAGENS + "/" + maosLeves.getId(),
                "/api/v1/configuracoes/classes/" + classe, "/api/v1/configuracoes/racas/" + raca)) {
            como(mestre, delete(url)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("aptidão (como requisito)")));
        }
    }
}
