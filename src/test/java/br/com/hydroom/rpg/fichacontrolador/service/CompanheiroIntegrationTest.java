package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.ContratoMvcTestBase;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Companheiros: ficha curta ligada a um dono")
class CompanheiroIntegrationTest extends ContratoMvcTestBase {

    private Long kael;
    private Long lobo;
    private Long vigor;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        kael = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Kael\",\"jogadorId\":" + jogador.getId() + "}",
                jogo.getId());
        mudarStatus(kael, FichaStatus.ATIVA);
        como(mestre, put("/api/v1/fichas/{f}/xp", kael).content("{\"xp\":6000}")).andExpect(status().isOk());
        lobo = criarEObterId("/api/v1/jogos/{j}/npcs", "{\"nome\":\"Lobo\"}", jogo.getId());
        mudarStatus(lobo, FichaStatus.ATIVA);
        vigor = entityManager.createQuery(
                        "select a.id from AtributoConfig a where a.jogo.id = :j and a.nome = 'Vigor'", Long.class)
                .setParameter("j", jogo.getId()).getSingleResult();
    }

    @Test
    @DisplayName("Nasce ativo, no nível do dono, cheio, do mesmo jogador, e não conta como personagem")
    void nasceProntoEForaDaContagem() throws Exception {
        assertThat((Integer) ler(como(mestre, get("/api/v1/fichas/{f}", kael)), "$.nivel")).isEqualTo(3);
        int antes = ler(como(mestre, get("/api/v1/jogos/{j}/dashboard", jogo.getId())), "$.totalFichas");

        Map<String, Object> iris = ler(pedirCompanheiro(mestre, kael, "Íris")
                .andExpect(status().isCreated()), "$");

        assertThat(iris).containsEntry("status", "ATIVA").containsEntry("nivel", 3).containsEntry("xp", 6000)
                .containsEntry("jogadorId", jogador.getId().intValue()).containsEntry("isNpc", false)
                .containsEntry("donoFichaId", kael.intValue()).containsEntry("donoNome", "Kael")
                .containsEntry("tipoCompanheiro", "Águia");
        Map<String, Object> resumo = resumo(mestre, id(iris));
        assertThat((Integer) resumo.get("vidaTotal")).isPositive();
        assertThat(resumo.get("vidaAtual")).isEqualTo(resumo.get("vidaTotal"));
        assertThat((Integer) ler(como(mestre, get("/api/v1/jogos/{j}/dashboard", jogo.getId())), "$.totalFichas"))
                .isEqualTo(antes);
    }

    @Test
    @DisplayName("Nenhuma lista nem contagem de personagens e NPCs o inclui")
    void foraDasListas() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Long presa = companheiro(lobo, "Presa");

        for (String url : List.of("/api/v1/jogos/{j}/fichas", "/api/v1/jogos/{j}/fichas?nome=a")) {
            assertThat(ids(mestre, url)).containsExactly(kael);
            assertThat(ids(jogador, url)).containsExactly(kael);
        }
        assertThat(ids(jogador, "/api/v1/jogos/{j}/fichas/minhas")).containsExactly(kael);
        assertThat(ids(mestre, "/api/v1/jogos/{j}/npcs")).containsExactly(lobo);

        Map<String, Object> painel = ler(como(mestre, get("/api/v1/jogos/{j}/dashboard", jogo.getId())), "$");
        assertThat(painel).containsEntry("totalFichas", 1).containsEntry("fichasPorNivel", Map.of("3", 1));
        assertThat((List<?>) painel.get("ultimasAlteracoes")).hasSize(1);
        List<Map<String, Object>> meus = ler(como(jogador, get("/api/v1/jogos/meus")), "$");
        assertThat(meus).singleElement().satisfies(j -> assertThat(j).containsEntry("meusPersonagens", 1));

        como(mestre, post("/api/v1/fichas/{f}/visibilidade", lobo)
                .content("{\"jogadoresIds\":[" + jogador.getId() + "]}")).andExpect(status().isOk());
        assertThat((String) ler(como(mestre, get("/api/v1/fichas/{f}/visibilidade", lobo)),
                "$.jogadoresComAcesso[0].nomePersonagem")).isEqualTo("Kael");

        assertThat(ids(mestre, "/api/v1/jogos/{j}/companheiros")).containsExactly(iris, presa);
        assertThat(ids(mestre, "/api/v1/jogos/{j}/companheiros?donoId=" + lobo)).containsExactly(presa);
    }

    @Test
    @DisplayName("Jogador dono usa o companheiro, mas os números são do Mestre; outro jogador não entra")
    void permissoesDoJogador() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Usuario outro = criarUsuario("Outro", "JOGADOR");
        participar(jogo, outro, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        como(jogador, get("/api/v1/fichas/{f}", iris)).andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/vida", iris).content("{\"vidaAtual\":1}")).andExpect(status().isOk());
        como(jogador, post("/api/v1/fichas/{f}/habilidades", iris)
                .content("{\"nome\":\"Garras\",\"danoEfeito\":\"1d6\"}")).andExpect(status().isCreated());
        assertThat(ids(jogador, "/api/v1/jogos/{j}/companheiros")).containsExactly(iris);

        Long aptidao = primeiro("select a.id from AptidaoConfig a where a.jogo.id = :j order by a.id");
        Long vantagem = primeiro("select v.id from VantagemConfig v where v.jogo.id = :j "
                + "and v.tipoVantagem = 'VANTAGEM' order by v.id");
        como(jogador, put("/api/v1/fichas/{f}/atributos", iris)
                .content("[{\"atributoConfigId\":" + vigor + ",\"base\":9}]")).andExpect(status().isForbidden());
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", iris)
                .content("[{\"aptidaoConfigId\":" + aptidao + ",\"base\":1}]")).andExpect(status().isForbidden());
        como(jogador, post("/api/v1/fichas/{f}/vantagens", iris)
                .content("{\"vantagemConfigId\":" + vantagem + "}")).andExpect(status().isForbidden());
        Number linha = ler(como(mestre, post("/api/v1/fichas/{f}/vantagens", iris)
                .content("{\"vantagemConfigId\":" + vantagem + "}")), "$.id");
        como(jogador, put("/api/v1/fichas/{f}/vantagens/{v}", iris, linha)).andExpect(status().isForbidden());
        como(jogador, post("/api/v1/fichas/{f}/duplicar", iris).content("{\"novoNome\":\"Cópia\"}"))
                .andExpect(status().isForbidden());
        pedirCompanheiro(jogador, kael, "Minha").andExpect(status().isForbidden());

        como(outro, get("/api/v1/fichas/{f}", iris)).andExpect(status().isForbidden());
        como(outro, get("/api/v1/fichas/{f}/resumo", iris)).andExpect(status().isForbidden());
        como(outro, put("/api/v1/fichas/{f}/vida", iris).content("{\"vidaAtual\":1}"))
                .andExpect(status().isForbidden());
        assertThat(ids(outro, "/api/v1/jogos/{j}/companheiros")).isEmpty();
        assertThat(ids(outro, "/api/v1/jogos/{j}/companheiros?donoId=" + kael)).isEmpty();
        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        assertThat(ids(estranho, "/api/v1/jogos/{j}/companheiros")).isEmpty();
    }

    @Test
    @DisplayName("Mestre banido ou pendente não lista os companheiros dos outros nem muda os números")
    void mestreSemAprovacao() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Long bruxo = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Bruxo\",\"jogadorId\":" + mestre.getId() + "}",
                jogo.getId());
        mudarStatus(bruxo, FichaStatus.ATIVA);
        Long corvo = companheiro(bruxo, "Corvo");
        // Continua na mesa como jogador, dono de um companheiro: sobra o que um jogador pode
        participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        String atributos = "[{\"atributoConfigId\":" + vigor + ",\"base\":9}]";

        for (StatusParticipante situacao : List.of(StatusParticipante.BANIDO, StatusParticipante.PENDENTE)) {
            entityManager.createQuery("update JogoParticipante p set p.status = :s "
                            + "where p.jogo.id = :j and p.usuario.id = :u and p.role = :r")
                    .setParameter("s", situacao).setParameter("j", jogo.getId())
                    .setParameter("u", mestre.getId()).setParameter("r", RoleJogo.MESTRE).executeUpdate();
            entityManager.clear();

            assertThat(ids(mestre, "/api/v1/jogos/{j}/companheiros")).containsExactly(corvo);
            como(mestre, put("/api/v1/fichas/{f}/atributos", iris).content(atributos))
                    .andExpect(status().isForbidden());
            como(mestre, put("/api/v1/fichas/{f}/atributos", corvo).content(atributos))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("Sem limite: o Mestre passa dos pontos do nível e o resumo mostra 0 pontos")
    void semSaldo() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Long aptidao = primeiro("select a.id from AptidaoConfig a where a.jogo.id = :j order by a.id");
        Long cara = primeiro("select v.id from VantagemConfig v where v.jogo.id = :j "
                + "and v.tipoVantagem = 'VANTAGEM' order by v.id");

        como(mestre, put("/api/v1/fichas/{f}", iris).content("{\"semLimiteDePontos\":true}")).andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}/atributos", iris)
                .content("[{\"atributoConfigId\":" + vigor + ",\"base\":500}]")).andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}/aptidoes", iris)
                .content("[{\"aptidaoConfigId\":" + aptidao + ",\"base\":500}]")).andExpect(status().isOk());
        como(mestre, post("/api/v1/fichas/{f}/vantagens", iris)
                .content("{\"vantagemConfigId\":" + cara + "}")).andExpect(status().isCreated());
        como(mestre, put("/api/v1/fichas/{f}", iris).content("{\"nome\":\"Íris II\"}")).andExpect(status().isOk());

        assertThat(resumo(mestre, iris)).containsEntry("pontosAtributoDisponiveis", 0)
                .containsEntry("pontosAptidaoDisponiveis", 0).containsEntry("pontosVantagemDisponiveis", 0);
    }

    @Test
    @DisplayName("De NPC: o jogador não o lista, e nunca fica sabendo de quem é")
    void donoDeNpcNaoChegaAoJogador() throws Exception {
        Long presa = companheiro(lobo, "Presa");
        assertThat(ids(jogador, "/api/v1/jogos/{j}/companheiros")).isEmpty();
        assertThat(ids(jogador, "/api/v1/jogos/{j}/companheiros?donoId=" + lobo)).isEmpty();

        for (boolean liberado : new boolean[]{false, true}) {
            como(mestre, patch("/api/v1/fichas/{f}/visibilidade/global", presa)
                    .content("{\"visivelGlobalmente\":true}")).andExpect(status().isOk());
            if (liberado) {
                como(mestre, post("/api/v1/fichas/{f}/visibilidade", presa)
                        .content("{\"jogadoresIds\":[" + jogador.getId() + "]}")).andExpect(status().isOk());
            }
            List<Map<String, Object>> lista = ler(como(jogador, get("/api/v1/jogos/{j}/fichas", jogo.getId())), "$");
            Map<String, Object> naLista = lista.stream().filter(f -> id(f).equals(presa)).findFirst().orElseThrow();
            Map<String, Object> porId = ler(como(jogador, get("/api/v1/fichas/{f}", presa))
                    .andExpect(status().isOk()), "$");
            for (Map<String, Object> visto : List.of(naLista, porId)) {
                assertThat(visto.get("donoFichaId")).isNull();
                assertThat(visto.get("donoNome")).isNull();
                assertThat(visto.get("tipoCompanheiro")).isNull();
            }
        }
        assertThat((Map<String, Object>) ler(como(mestre, get("/api/v1/fichas/{f}", presa)), "$"))
                .containsEntry("donoFichaId", lobo.intValue()).containsEntry("donoNome", "Lobo");
    }

    @Test
    @DisplayName("Recusas: companheiro de companheiro, dono fora de jogo e atributo de outro jogo")
    void recusas() throws Exception {
        Long iris = companheiro(kael, "Íris");
        pedirCompanheiro(mestre, iris, "Filhote").andExpect(status().isUnprocessableEntity());

        Long rascunho = criarEObterId("/api/v1/jogos/{j}/fichas", "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Rascunho\"}",
                jogo.getId());
        pedirCompanheiro(mestre, rascunho, "Cedo").andExpect(status().isUnprocessableEntity());

        como(mestre, post("/api/v1/fichas/{f}/companheiros", kael).content(
                "{\"nome\":\"X\",\"tipo\":\"Lobo\",\"atributos\":[{\"atributoConfigId\":999999,\"base\":1}]}"))
                .andExpect(status().isNotFound());
        como(mestre, post("/api/v1/fichas/{f}/companheiros", kael).content("{\"nome\":\"X\",\"tipo\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Atualizar: recusa raça e classe, grava nome e tipo; tipo em personagem é ignorado")
    void atualizar() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Long raca = primeiro("select r.id from Raca r where r.jogo.id = :j order by r.id");

        como(mestre, put("/api/v1/fichas/{f}", iris).content("{\"racaId\":" + raca + "}"))
                .andExpect(status().isBadRequest());
        como(mestre, put("/api/v1/fichas/{f}", iris).content("{\"tipoCompanheiro\":\" \"}"))
                .andExpect(status().isBadRequest());
        Map<String, Object> salva = ler(como(jogador, put("/api/v1/fichas/{f}", iris)
                .content("{\"nome\":\"Bruma\",\"tipoCompanheiro\":\"Falcão\"}")).andExpect(status().isOk()), "$");
        assertThat(salva).containsEntry("nome", "Bruma").containsEntry("tipoCompanheiro", "Falcão");

        Map<String, Object> personagem = ler(como(mestre, put("/api/v1/fichas/{f}", kael)
                .content("{\"tipoCompanheiro\":\"Águia\"}")).andExpect(status().isOk()), "$");
        assertThat(personagem.get("tipoCompanheiro")).isNull();
        assertThat(ids(mestre, "/api/v1/jogos/{j}/fichas")).containsExactly(kael);
    }

    @Test
    @DisplayName("Duplicar e excluir: o personagem vai sem eles; o companheiro repete dono; o NPC leva os dele")
    void duplicarEExcluir() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Long presa = companheiro(lobo, "Presa");

        Long copiaDeKael = ((Number) ler(como(mestre, post("/api/v1/fichas/{f}/duplicar", kael)
                .content("{\"novoNome\":\"Kael 2\"}")), "$.fichaId")).longValue();
        assertThat(ids(mestre, "/api/v1/jogos/{j}/companheiros?donoId=" + copiaDeKael)).isEmpty();

        Long gemea = ((Number) ler(como(mestre, post("/api/v1/fichas/{f}/duplicar", iris)
                .content("{\"novoNome\":\"Íris 2\",\"manterJogador\":false}")), "$.fichaId")).longValue();
        Map<String, Object> copia = ler(como(mestre, get("/api/v1/fichas/{f}", gemea)), "$");
        assertThat(copia).containsEntry("donoFichaId", kael.intValue()).containsEntry("tipoCompanheiro", "Águia")
                .containsEntry("jogadorId", jogador.getId().intValue()).containsEntry("status", "ATIVA");
        Map<String, Object> resumo = resumo(mestre, gemea);
        assertThat(resumo.get("vidaAtual")).isEqualTo(resumo.get("vidaTotal"));

        como(mestre, delete("/api/v1/fichas/{f}", lobo)).andExpect(status().isNoContent());
        como(mestre, get("/api/v1/fichas/{f}", presa)).andExpect(status().isNotFound());
        assertThat(ids(mestre, "/api/v1/jogos/{j}/companheiros")).containsExactly(iris, gemea);
    }

    @Test
    @DisplayName("Mudar a configuração recalcula o companheiro")
    void recalculaComAConfiguracao() throws Exception {
        Long iris = companheiro(kael, "Íris");
        int antes = (Integer) resumo(mestre, iris).get("vidaTotal");

        sincronizar();
        entityManager.createQuery("update FichaVida v set v.vidaTotal = 0 where v.ficha.id = :f")
                .setParameter("f", iris).executeUpdate();
        sincronizar();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        recalculo.recalcular(jogo.getId());
        SecurityContextHolder.clearContext();
        sincronizar();

        assertThat((Integer) resumo(mestre, iris).get("vidaTotal")).isEqualTo(antes);
    }

    @Test
    @DisplayName("No companheiro, o golpe numa parte também para no que ela tem")
    void golpeNaParteDoCompanheiro() throws Exception {
        Long iris = companheiro(kael, "Íris");
        sincronizar();
        Long braco = primeiro("select m.id from MembroCorpoConfig m where m.jogo.id = :j and m.nome = 'Braço Direito'");
        entityManager.createNativeQuery("UPDATE ficha_vida SET vida_atual = 100, vida_total = 100 WHERE ficha_id = ?1")
                .setParameter(1, iris).executeUpdate();
        entityManager.createNativeQuery(
                        "UPDATE ficha_vida_membros SET vida = 10 WHERE ficha_id = ?1 AND membro_corpo_config_id = ?2")
                .setParameter(1, iris).setParameter(2, braco).executeUpdate();
        sincronizar();

        como(mestre, post("/api/v1/fichas/{f}/sessao/acoes", iris).content(
                "{\"acoes\":[{\"id\":\"golpe-" + iris + "-parte\",\"tipo\":\"MEMBRO\",\"valor\":-100,\"membroId\":"
                        + braco + "}]}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.resultados[0].vida").value(-10))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.estado.vidaAtual").value(90));
    }

    // ==================== apoio ====================

    @org.springframework.beans.factory.annotation.Autowired
    private br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService recalculo;

    private void mudarStatus(Long ficha, FichaStatus status) {
        sincronizar();
        entityManager.find(Ficha.class, ficha).setStatus(status);
        sincronizar();
    }

    private ResultActions pedirCompanheiro(Usuario quem, Long dono, String nome) throws Exception {
        return como(quem, post("/api/v1/fichas/{f}/companheiros", dono).content(
                "{\"nome\":\"" + nome + "\",\"tipo\":\"Águia\",\"atributos\":[{\"atributoConfigId\":" + vigor
                        + ",\"base\":4}]}"));
    }

    private Long companheiro(Long dono, String nome) throws Exception {
        return ((Number) ler(pedirCompanheiro(mestre, dono, nome).andExpect(status().isCreated()), "$.id"))
                .longValue();
    }

    private List<Long> ids(Usuario quem, String url) throws Exception {
        List<Map<String, Object>> fichas = ler(como(quem, get(url, jogo.getId())).andExpect(status().isOk()), "$");
        return fichas.stream().map(CompanheiroIntegrationTest::id).toList();
    }

    private static Long id(Map<String, Object> ficha) {
        return ((Number) ficha.get("id")).longValue();
    }

    private Map<String, Object> resumo(Usuario quem, Long ficha) throws Exception {
        return ler(como(quem, get("/api/v1/fichas/{f}/resumo", ficha)).andExpect(status().isOk()), "$");
    }

    private Long primeiro(String jpql) {
        return entityManager.createQuery(jpql, Long.class).setParameter("j", jogo.getId())
                .setMaxResults(1).getSingleResult();
    }
}
