package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Insólitus secreto: varredura de todas as leituras, por perfil")
class SegredoDeVantagemVarreduraTest extends ContratoMvcTestBase {
    static final String SEGREDO = "Olho Que Ninguém Conhece";
    static final String SIGLA = "ZQKW";
    @Autowired VantagemConfigRepository vantagens;
    @Autowired ConfiguracaoClasseRepository classes;
    @Autowired ConfiguracaoRacaRepository racas;
    @Autowired ItemConfigRepository itens;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping rotas;
    VantagemConfig secreta, comum; ClassePersonagem classe; Raca raca; ItemConfig item, queDa;
    Usuario dono, pendente, banido, admin;
    Long doJogador, doDono, doBanido, npc;

    @BeforeEach void plantar() throws Exception {
        dono = criarUsuario("Dono", "JOGADOR"); pendente = criarUsuario("Pendente", "JOGADOR");
        banido = criarUsuario("Banido", "JOGADOR"); admin = criarUsuario("Admin", "ADMIN");
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participar(jogo, dono, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        JogoParticipante pb = participar(jogo, banido, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participar(jogo, pendente, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        secreta = vantagens.save(VantagemConfig.builder().jogo(jogo).nome(SEGREDO).sigla(SIGLA)
                .tipoVantagem(TipoVantagem.INSOLITUS).formulaCusto("0").nivelMaximo(3).ordemExibicao(999).build());
        entityManager.persist(VantagemEfeito.builder().vantagemConfig(secreta).tipoEfeito(TipoEfeito.DADO_UP).dadoFaces("4,6,8").build());
        comum = vantagens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream().filter(v -> v.getTipoVantagem() == TipoVantagem.VANTAGEM).findFirst().orElseThrow();
        entityManager.persist(VantagemPreRequisito.builder().vantagem(comum).tipo(TipoPreRequisito.VANTAGEM).requisito(secreta).nivelMinimo(1).build());
        classe = classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        entityManager.persist(ClasseVantagemPreDefinida.builder().classePersonagem(classe).vantagemConfig(secreta).nivel(20).build());
        raca = racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        entityManager.persist(RacaVantagemPreDefinida.builder().raca(raca).vantagemConfig(secreta).nivel(20).build());
        item = itens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        for (String alvo : List.of(SEGREDO, SIGLA)) requisito(alvo);
        // Um item que empresta o segredo: está no catálogo e no inventário só do NPC
        queDa = itens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(1);
        entityManager.persist(ItemEfeito.builder().itemConfig(queDa).tipoEfeito(TipoItemEfeito.DA_VANTAGEM)
                .dadiva(Dadiva.builder().vantagemAlvo(secreta).vantagemNivel(1).build()).build());
        sincronizar();
        doJogador = ficha(jogador); doDono = ficha(dono); doBanido = ficha(banido);
        npc = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId()).content("{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Vilao\"}")), "$.id")).longValue();
        for (Long f : List.of(doDono, doBanido, npc)) {
            assertThat(status(mestre, post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", f, secreta.getId()))).isEqualTo(201);
        }
        for (Long f : List.of(doJogador, doDono, npc)) {
            assertThat(status(mestre, post("/api/v1/fichas/{f}/itens", f).content("{\"itemConfigId\":" + item.getId() + ",\"quantidade\":1,\"forcarAdicao\":true}"))).isEqualTo(201);
        }
        assertThat(status(mestre, post("/api/v1/fichas/{f}/itens", npc).content("{\"itemConfigId\":" + queDa.getId() + ",\"quantidade\":1,\"forcarAdicao\":true}"))).isEqualTo(201);
        pb = entityManager.find(JogoParticipante.class, pb.getId()); pb.setStatus(StatusParticipante.BANIDO);
        sincronizar();
    }
    void requisito(String alvo) { entityManager.persist(ItemRequisito.builder().itemConfig(entityManager.getReference(ItemConfig.class, item.getId())).tipo(TipoRequisito.VANTAGEM).alvo(alvo).valorMinimo(1).build()); }
    Long ficha(Usuario u) throws Exception {
        return ((Number) ler(como(u, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content("{\"jogoId\":" + jogo.getId() + ",\"nome\":\"F\"}")), "$.id")).longValue();
    }
    int status(Usuario u, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder r) throws Exception { return como(u, r).andReturn().getResponse().getStatus(); }
    String corpo(Usuario u, String url, Object... v) throws Exception { return como(u, get(url, v)).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8); }

    /** Todas as rotas GET do sistema. */
    SortedSet<String> varrer(Usuario u) throws Exception {
        List<Long> ids = List.of(jogo.getId(), comum.getId(), secreta.getId(), classe.getId(), raca.getId(), item.getId(), queDa.getId(), doJogador, doDono, doBanido, npc);
        Set<String> urls = new TreeSet<>();
        rotas.getHandlerMethods().keySet().stream().filter(r -> r.getMethodsCondition().getMethods().contains(RequestMethod.GET))
            .flatMap(r -> r.getPatternValues().stream()).filter(p -> p.startsWith("/api") && !p.equals("/api/v1/eventos"))
            .forEach(p -> { for (Long id : ids) urls.add(p.replace("{jogoId}", jogo.getId().toString()).replaceAll("\\{[^}]+}", id.toString())); });
        SortedSet<String> vazou = new TreeSet<>(); int ok = 0;
        for (String url : urls) {
            var r = como(u, get(url + "?jogoId=" + jogo.getId())).andReturn().getResponse();
            String c = r.getContentAsString(StandardCharsets.UTF_8);
            if (r.getStatus() == 200) ok++;
            if (c.contains(SEGREDO) || c.contains(SIGLA) || (r.getStatus() == 200 && c.matches("(?s).*\"(vantagemConfigId|requisitoId|entityId)\":" + secreta.getId() + "\\b.*"))) vazou.add(r.getStatus() + " " + url);
        }
        return vazou;
    }

    @Test void jogadorSem() throws Exception { assertThat(varrer(jogador)).isEmpty(); }
    @Test void pendenteNaoVe() throws Exception { assertThat(varrer(pendente)).isEmpty(); }
    @Test void banidoQueTinha() throws Exception { assertThat(varrer(banido)).isEmpty(); }
    @Test void npcVisivelATodos() throws Exception {
        assertThat(status(mestre, patch("/api/v1/fichas/{f}/visibilidade/global", npc).content("{\"visivelGlobalmente\":true}"))).isEqualTo(200);
        assertThat(varrer(jogador)).isEmpty();
    }
    @Test void npcComNumerosLiberados() throws Exception {
        entityManager.persist(FichaVisibilidade.builder().ficha(entityManager.getReference(Ficha.class, npc)).jogadorId(jogador.getId()).build());
        assertThat(varrer(jogador)).isEmpty();
        assertThat(status(jogador, get("/api/v1/fichas/{f}/estado-combate", npc))).isEqualTo(403);
        assertThat(corpo(mestre, "/api/v1/fichas/{f}/estado-combate", npc)).contains(SEGREDO);
    }
    @Test void donoMestreAdminNaoPerdem() throws Exception {
        var d = varrer(dono); var m = varrer(mestre); var a = varrer(admin);
        String v = "200 /api/v1/configuracoes/vantagens";
        assertThat(d).contains(v, v + "/" + secreta.getId(), "200 /api/v1/fichas/" + doDono + "/vantagens");
        assertThat(m).containsAll(d); assertThat(a).contains(v, v + "/" + secreta.getId());
    }
    @Test void mestreContinuaLendoORequisitoQueNaoCasa() throws Exception {
        requisito("Nome Que Não Existe"); sincronizar();
        String url = "/api/v1/configuracoes/itens/{i}/requisitos";
        assertThat(corpo(mestre, url, item.getId())).contains("Nome Que Não Existe", SEGREDO);
        assertThat(corpo(admin, url, item.getId())).contains("Nome Que Não Existe", SEGREDO);
        assertThat(corpo(dono, url, item.getId())).contains(SEGREDO, SIGLA).doesNotContain("Nome Que Não Existe");
        assertThat(corpo(jogador, url, item.getId())).doesNotContain("Nome Que Não Existe", SEGREDO);
    }
    @Test void renomeadoNaoDeixaONomeAntigo() throws Exception {
        entityManager.createNativeQuery("update vantagem_config set nome='Outro Nome', sigla='WWWW' where id=?1").setParameter(1, secreta.getId()).executeUpdate();
        sincronizar();
        assertThat(varrer(jogador)).isEmpty();
    }
    @Test void renomeadoPelaTela() throws Exception {
        int s = status(mestre, put("/api/v1/configuracoes/vantagens/{v}", secreta.getId()).content("{\"nome\":\"Outro Nome\",\"sigla\":\"WWWW\",\"nivelMaximo\":3,\"formulaCusto\":\"0\",\"tipoVantagem\":\"INSOLITUS\"}"));
        assertThat(s).isEqualTo(200);
        assertThat(varrer(jogador)).isEmpty();
    }
    @Test void nomeQuaseIgualDeVantagemComum() throws Exception {
        vantagens.save(VantagemConfig.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome("Olho Que Ninguem Conhece").tipoVantagem(TipoVantagem.VANTAGEM).formulaCusto("1").nivelMaximo(1).ordemExibicao(998).build());
        requisito("Olho Que Ninguem Conhece"); sincronizar();
        assertThat(corpo(jogador, "/api/v1/configuracoes/itens/{i}/requisitos", item.getId())).contains("Olho Que Ninguem Conhece");
    }
    @Test void quemTemOItemConheceOQueEleDa() throws Exception {
        String url = "/api/v1/configuracoes/itens/{i}/efeitos";
        assertThat(corpo(jogador, url, queDa.getId())).contains("que só o Mestre concede").doesNotContain(SEGREDO);
        assertThat(corpo(mestre, url, queDa.getId())).contains(SEGREDO);
        assertThat(status(mestre, post("/api/v1/fichas/{f}/itens", doJogador).content("{\"itemConfigId\":" + queDa.getId() + ",\"quantidade\":1,\"forcarAdicao\":true}"))).isEqualTo(201);
        sincronizar();
        assertThat(corpo(jogador, url, queDa.getId())).contains(SEGREDO);
    }
    @Test void escondidaIgualAInexistente() throws Exception {
        for (String url : List.of("/api/v1/configuracoes/vantagens/{v}", "/api/v1/configuracoes/vantagens/{v}/prerequisitos", "/api/v1/jogos/" + jogo.getId() + "/configuracoes/vantagens/{v}/efeitos")) {
            String a = corpo(jogador, url, secreta.getId()), b = corpo(jogador, url, 99999999L);
            assertThat(a.replaceAll("\"timestamp\":\"[^\"]*\"", "").replace(secreta.getId().toString(), "N")).isEqualTo(b.replaceAll("\"timestamp\":\"[^\"]*\"", "").replace("99999999", "N"));
        }
        assertThat(corpo(jogador, "/api/v1/configuracoes/vantagens?jogoId={j}&nome=Olho Que", jogo.getId())).isEqualTo("[]");
    }
}
