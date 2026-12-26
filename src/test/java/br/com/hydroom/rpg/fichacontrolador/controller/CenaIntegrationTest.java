package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.service.CenaService;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-120: NPCs em cena e grupos")
class CenaIntegrationTest extends ContratoMvcTestBase {

    private static final String BASE = "/api/v1/jogos/{j}";

    @Autowired private JdbcTemplate jdbc;
    @Autowired private CenaService cenaService;

    private Long n1;
    private Long n2;
    private Long n3;
    private Long n4;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        n1 = npc(jogo, mestre, "Orc 1");
        n2 = npc(jogo, mestre, "Orc 2");
        n3 = npc(jogo, mestre, "Orc 3");
        n4 = npc(jogo, mestre, "Orc 4");
    }

    private Long npc(Jogo alvo, Usuario dono, String nome) throws Exception {
        Long id = ((Number) ler(como(dono, post(BASE + "/npcs", alvo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\"}".formatted(alvo.getId(), nome)))
                .andExpect(status().isCreated()), "$.id")).longValue();
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", id);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 20, vida_total = 20 WHERE ficha_id = ?", id);
        return id;
    }

    private static String lista(Long... ids) {
        return Arrays.stream(ids).map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }

    private ResultActions cena() throws Exception {
        return como(mestre, get(BASE + "/cena", jogo.getId())).andExpect(status().isOk());
    }

    private ResultActions npcs(boolean emCena, Long... ids) throws Exception {
        return como(mestre, put(BASE + "/cena/npcs", jogo.getId())
                .content("{\"fichaIds\":%s,\"emCena\":%s}".formatted(lista(ids), emCena)));
    }

    private static String grupo(String nome, Long... ids) {
        return "{\"nome\":\"%s\",\"cor\":\"#aa0000\",\"fichaIds\":%s}".formatted(nome, lista(ids));
    }

    private Long criarGrupo(String nome, Long... ids) throws Exception {
        List<Number> id = ler(como(mestre, post(BASE + "/npc-grupos", jogo.getId()).content(grupo(nome, ids)))
                .andExpect(status().isCreated()), "$.grupos[?(@.nome=='" + nome + "')].id");
        return id.getFirst().longValue();
    }

    private ResultActions grupoEmCena(Long grupoId, boolean emCena) throws Exception {
        return como(mestre, put(BASE + "/npc-grupos/{g}/cena", jogo.getId(), grupoId)
                .content("{\"emCena\":%s}".formatted(emCena))).andExpect(status().isOk());
    }

    private List<Long> emCena() throws Exception {
        List<Number> ids = ler(cena(), "$.npcs[*].fichaId");
        return ids.stream().map(Number::longValue).toList();
    }

    @Test
    @DisplayName("Jogo sem nada: cena vazia, e os NPCs continuam na lista")
    void vazio() throws Exception {
        cena().andExpect(jsonPath("$.npcs", empty())).andExpect(jsonPath("$.grupos", empty()));
        como(mestre, get(BASE + "/npcs", jogo.getId())).andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    @DisplayName("Pôr, repetir e tirar não toca na ficha")
    void poeETira() throws Exception {
        sincronizar();
        String consulta = "SELECT f.updated_at, v.vida_atual, v.updated_at AS da_vida FROM fichas f "
                + "JOIN ficha_vida v ON v.ficha_id = f.id WHERE f.id = ?";
        Map<String, Object> antes = jdbc.queryForMap(consulta, n1);

        npcs(true, n1, n2).andExpect(status().isOk());
        npcs(true, n1, n2).andExpect(jsonPath("$.npcs.length()").value(2));
        npcs(false, n2).andExpect(jsonPath("$.npcs[*].nome", contains("Orc 1")))
                .andExpect(jsonPath("$.npcs[0].dePe").value(true));
        sincronizar();

        assertThat(jdbc.queryForMap(consulta, n1)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Sair um grupo deixa quem está em outro grupo em cena")
    void doisGrupos() throws Exception {
        Long a = criarGrupo("A", n1, n2);
        Long b = criarGrupo("B", n2, n3);
        cena().andExpect(jsonPath("$.grupos[*].emCena", contains(false, false)));
        grupoEmCena(a, true);
        grupoEmCena(b, true);

        grupoEmCena(a, false);
        assertThat(emCena()).containsExactly(n2, n3);
        grupoEmCena(b, false);
        assertThat(emCena()).isEmpty();
    }

    @Test
    @DisplayName("Saindo o último, o grupo sai; grupo vazio não entra")
    void ultimoSai() throws Exception {
        Long a = criarGrupo("A", n1, n2);
        grupoEmCena(a, true);

        npcs(false, n1).andExpect(jsonPath("$.grupos[0].emCena").value(true));
        npcs(false, n2).andExpect(jsonPath("$.grupos[0].emCena").value(false));
        npcs(true, n1).andExpect(jsonPath("$.grupos[0].emCena").value(false));

        Long vazio = criarGrupo("Vazio");
        como(mestre, put(BASE + "/npc-grupos/{g}/cena", jogo.getId(), vazio).content("{\"emCena\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Este grupo não tem NPCs."));
    }

    @Test
    @DisplayName("Editar grupo em cena põe o novo e não tira o que saiu do grupo")
    void editarEmCena() throws Exception {
        Long a = criarGrupo("A", n1, n2);
        grupoEmCena(a, true);

        como(mestre, put(BASE + "/npc-grupos/{g}", jogo.getId(), a).content(grupo("A", n4, n2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grupos[0].fichaIds", containsInAnyOrder(n2.intValue(), n4.intValue())));

        assertThat(emCena()).containsExactly(n1, n2, n4);
    }

    @Test
    @DisplayName("Apagar o grupo não mexe na cena; o nome volta a valer e não se repete")
    void apagarENomes() throws Exception {
        Long a = criarGrupo("goblins", n1);
        grupoEmCena(a, true);
        como(mestre, post(BASE + "/npc-grupos", jogo.getId()).content(grupo("Goblins")))
                .andExpect(status().isConflict());

        como(mestre, delete(BASE + "/npc-grupos/{g}", jogo.getId(), a)).andExpect(status().isOk())
                .andExpect(jsonPath("$.grupos", empty()))
                .andExpect(jsonPath("$.npcs[*].fichaId", contains(n1.intValue())));
        criarGrupo("Goblins", n1);
        como(mestre, get(BASE + "/npcs", jogo.getId())).andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    @DisplayName("Vida limitada ao total, caído e morto não estão de pé, excluído some")
    void vidaEExcluido() throws Exception {
        criarGrupo("A", n1, n2, n3, n4);
        npcs(true, n1, n2, n3, n4);
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 99 WHERE ficha_id = ?", n1);
        jdbc.update("UPDATE ficha_vida SET vida_atual = -3 WHERE ficha_id = ?", n2);
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", n3);
        jdbc.update("UPDATE fichas SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", n4);

        cena().andExpect(jsonPath("$.npcs[*].nome", contains("Orc 1", "Orc 2", "Orc 3")))
                .andExpect(jsonPath("$.npcs[*].vidaAtual", contains(20, 0, 20)))
                .andExpect(jsonPath("$.npcs[*].dePe", contains(true, false, false)))
                .andExpect(jsonPath("$.grupos[0].fichaIds",
                        contains(n1.intValue(), n2.intValue(), n3.intValue())));
    }

    @Test
    @DisplayName("Personagem, companheiro, NPC de outro jogo e id inexistente são recusados sem gravar")
    void soNpcDoJogo() throws Exception {
        Long heroi = ((Number) ler(como(jogador, post(BASE + "/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated()), "$.id")).longValue();
        Long companheiro = npc(jogo, mestre, "Lobo");
        sincronizar();
        jdbc.update("UPDATE fichas SET dono_ficha_id = ? WHERE id = ?", heroi, companheiro);
        Jogo outro = criarJogo(mestre, "Outro jogo");
        Long deFora = npc(outro, mestre, "De fora");

        for (Long id : List.of(heroi, companheiro, deFora, 999999L)) {
            npcs(true, n1, id).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Escolha só NPCs deste jogo."));
            como(mestre, post(BASE + "/npc-grupos", jogo.getId()).content(grupo("X", n1, id)))
                    .andExpect(status().isBadRequest());
        }
        cena().andExpect(jsonPath("$.npcs", empty())).andExpect(jsonPath("$.grupos", empty()));
    }

    @Test
    @DisplayName("Jogador e Mestre de outro jogo: 403; grupo de outro jogo: 404")
    void acessos() throws Exception {
        Long a = criarGrupo("A", n1);
        Usuario outroMestre = criarUsuario("Outro Mestre", "MESTRE");
        Jogo outro = criarJogo(outroMestre, "Jogo do outro");

        for (Usuario quem : List.of(jogador, outroMestre)) {
            for (var pedido : List.of(get(BASE + "/cena", jogo.getId()),
                    put(BASE + "/cena/npcs", jogo.getId()).content("{\"fichaIds\":[1],\"emCena\":true}"),
                    post(BASE + "/npc-grupos", jogo.getId()).content(grupo("B")),
                    put(BASE + "/npc-grupos/{g}", jogo.getId(), a).content(grupo("B")),
                    delete(BASE + "/npc-grupos/{g}", jogo.getId(), a),
                    put(BASE + "/npc-grupos/{g}/cena", jogo.getId(), a).content("{\"emCena\":true}"))) {
                como(quem, pedido).andExpect(status().isForbidden());
            }
        }
        como(outroMestre, delete(BASE + "/npc-grupos/{g}", outro.getId(), a)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A leitura custa o mesmo com 3 ou com 30 NPCs em cena")
    void consultasNaoCrescem() throws Exception {
        List<Long> todos = new ArrayList<>(List.of(n1, n2, n3));
        npcs(true, n1, n2, n3);
        criarGrupo("A", n1);
        long comTres = consultas();

        for (int i = 0; i < 27; i++) {
            todos.add(npc(jogo, mestre, "Goblin " + i));
        }
        npcs(true, todos.toArray(Long[]::new));
        for (int i = 0; i < 5; i++) {
            criarGrupo("Grupo " + i, todos.get(i));
        }

        assertThat(consultas()).isEqualTo(comTres);
    }

    private Long criarCena(String nome) throws Exception {
        List<Number> id = ler(como(mestre, post(BASE + "/cenas", jogo.getId()).content("{\"nome\":\"%s\"}".formatted(nome)))
                .andExpect(status().isCreated()), "$.cenas[?(@.nome=='" + nome + "')].id");
        return id.getFirst().longValue();
    }

    private ResultActions mover(Long cenaId, Long... ids) throws Exception {
        return como(mestre, put(BASE + "/cenas/mover", jogo.getId())
                .content("{\"fichaIds\":%s,\"cenaId\":%s}".formatted(lista(ids), cenaId)));
    }

    private ResultActions cenas() throws Exception {
        return como(mestre, get(BASE + "/cenas", jogo.getId())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Criar a primeira cena nova: a única de antes vira a primeira, sem perder NPC")
    void primeiraCena() throws Exception {
        npcs(true, n1, n2);
        cenas().andExpect(jsonPath("$.cenas", empty()));

        criarCena("Floresta");

        cenas().andExpect(jsonPath("$.cenas[*].nome", contains("Cena 1", "Floresta")))
                .andExpect(jsonPath("$.cenas[0].fichaIds", contains(n1.intValue(), n2.intValue())))
                .andExpect(jsonPath("$.cenas[1].fichaIds", empty()));
    }

    @Test
    @DisplayName("Na subida a cena única vira a primeira, uma vez só")
    void adotaUmaVez() throws Exception {
        npcs(true, n1);
        cenaService.adotarCenaUnica(jogo.getId());
        cenaService.adotarCenaUnica(jogo.getId());

        cenas().andExpect(jsonPath("$.cenas[*].nome", contains("Cena 1")))
                .andExpect(jsonPath("$.cenas[0].fichaIds", contains(n1.intValue())));
        assertThat(emCena()).containsExactly(n1);
    }

    @Test
    @DisplayName("Mover personagem, companheiro e NPC: uma cena por vez; sem cena ao tirar e ao apagar")
    void moverEApagar() throws Exception {
        Long heroi = ((Number) ler(como(jogador, post(BASE + "/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Herói\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated()), "$.id")).longValue();
        jdbc.update("UPDATE fichas SET dono_ficha_id = ? WHERE id = ?", heroi, n4);
        Long torre = criarCena("Torre");
        Long porao = criarCena("Porão");

        mover(torre, heroi, n1, n4).andExpect(status().isOk());
        mover(porao, n1).andExpect(jsonPath("$.cenas[1].fichaIds", containsInAnyOrder(heroi.intValue(), n4.intValue())))
                .andExpect(jsonPath("$.cenas[2].fichaIds", contains(n1.intValue())));
        // A tela antiga continua vendo só NPCs, e pôr em cena não tira de onde está
        npcs(true, n1, n2).andExpect(jsonPath("$.npcs[*].fichaId", contains(n1.intValue(), n2.intValue())));
        cenas().andExpect(jsonPath("$.cenas[0].fichaIds", contains(n2.intValue())))
                .andExpect(jsonPath("$.cenas[2].fichaIds", contains(n1.intValue())));

        mover(null, n2).andExpect(jsonPath("$.cenas[0].fichaIds", empty()));
        como(mestre, delete(BASE + "/cenas/{c}", jogo.getId(), porao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.cenas[*].nome", contains("Cena 1", "Torre")));
        assertThat(emCena()).isEmpty();
    }

    @Test
    @DisplayName("Nome repetido, ficha de outro jogo, cena de outro jogo e jogador são recusados")
    void recusas() throws Exception {
        Long torre = criarCena("Torre");
        como(mestre, post(BASE + "/cenas", jogo.getId()).content("{\"nome\":\"torre\"}"))
                .andExpect(status().isConflict());
        como(mestre, put(BASE + "/cenas/{c}", jogo.getId(), torre).content("{\"nome\":\"Cena 1\"}"))
                .andExpect(status().isConflict());
        como(mestre, put(BASE + "/cenas/{c}", jogo.getId(), torre).content("{\"nome\":\"Cais\"}"))
                .andExpect(jsonPath("$.cenas[1].nome").value("Cais"));
        Jogo outro = criarJogo(mestre, "Outro jogo");
        mover(torre, npc(outro, mestre, "De fora")).andExpect(status().isBadRequest());
        como(mestre, delete(BASE + "/cenas/{c}", outro.getId(), torre)).andExpect(status().isNotFound());
        for (var pedido : List.of(get(BASE + "/cenas", jogo.getId()),
                post(BASE + "/cenas", jogo.getId()).content("{\"nome\":\"Zz\"}"),
                put(BASE + "/cenas/mover", jogo.getId()).content("{\"fichaIds\":[1]}"),
                delete(BASE + "/cenas/{c}", jogo.getId(), torre))) {
            como(jogador, pedido).andExpect(status().isForbidden());
        }
    }

    private long consultas() throws Exception {
        Statistics estatisticas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        sincronizar();
        estatisticas.clear();
        cena();
        return estatisticas.getPrepareStatementCount();
    }
}
