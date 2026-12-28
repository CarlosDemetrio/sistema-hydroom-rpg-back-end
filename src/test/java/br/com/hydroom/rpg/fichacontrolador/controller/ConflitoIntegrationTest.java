package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.DadoDoConflito;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-121: conflito entre dois grupos")
class ConflitoIntegrationTest extends ContratoMvcTestBase {

    private static final String BASE = "/api/v1/jogos/{j}/conflitos";

    @MockitoBean private DadoDoConflito dado;
    @Autowired private JdbcTemplate jdbc;

    private Long grub;
    private Long tomas;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        var sorteio = new Random(7);
        when(dado.applyAsInt(anyInt())).thenAnswer(c -> sorteio.nextInt(c.<Integer>getArgument(0)) + 1);
        grub = npc("Grúb");
        tomas = npc("Tomas");
    }

    private Long npc(String nome) throws Exception {
        Long id = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"%s\"}".formatted(jogo.getId(), nome)))
                .andExpect(status().isCreated()), "$.id")).longValue();
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", id);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 20, vida_total = 20, teto = 20 WHERE ficha_id = ?", id);
        essencia(id, 0, 0);
        bonus(id, "BBA", 6);
        bonus(id, "BBM", 0);
        return id;
    }

    private void bonus(Long fichaId, String sigla, int total) {
        assertThat(jdbc.update("UPDATE ficha_bonus SET total = ? WHERE ficha_id = ? AND bonus_config_id = "
                + "(SELECT id FROM bonus_config WHERE jogo_id = ? AND sigla = ?)",
                total, fichaId, jogo.getId(), sigla)).isEqualTo(1);
    }

    private void essencia(Long fichaId, int total, int atual) {
        jdbc.update("UPDATE ficha_essencia SET total = ?, teto = ?, essencia_atual = ? WHERE ficha_id = ?",
                total, total, atual, fichaId);
    }

    private static String lado(String nome, Long... ids) {
        return "{\"nome\":\"%s\",\"fichaIds\":%s}".formatted(nome,
                List.of(ids).stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]")));
    }

    private static String pedido(String a, String b) {
        return "{\"ladoA\":%s,\"ladoB\":%s}".formatted(a, b);
    }

    private String umContraUm() {
        return pedido(lado("Goblins", grub), lado("Guardas", tomas));
    }

    private ResultActions previa(String corpo) throws Exception {
        return como(mestre, post(BASE + "/previa", jogo.getId()).content(corpo));
    }

    private Long lutar(String corpo) throws Exception {
        return ((Number) ler(como(mestre, post(BASE, jogo.getId()).content(corpo))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    private ResultActions acao(Long id, String acao) throws Exception {
        return como(mestre, post(BASE + "/{id}/" + acao, jogo.getId(), id));
    }

    private int vida(Long fichaId) {
        sincronizar();
        return jdbc.queryForObject("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private int essenciaAtual(Long fichaId) {
        sincronizar();
        return jdbc.queryForObject("SELECT essencia_atual FROM ficha_essencia WHERE ficha_id = ?",
                Integer.class, fichaId);
    }

    private static int perda(Object vidaDepois) {
        return 20 - (Integer) vidaDepois;
    }

    @Test
    @DisplayName("Prévia não grava, lutar grava sem mudar vida; caído e morto ficam de fora")
    void lutarNaoMudaVida() throws Exception {
        Long caido = npc("Caído");
        Long morto = npc("Morto");
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 0 WHERE ficha_id = ?", caido);
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", morto);
        String corpo = pedido(lado("", grub, caido, morto), lado("Guardas", tomas));

        previa(corpo).andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeA").value("Lado A"))
                .andExpect(jsonPath("$.participantes[*].nome", contains("Grúb", "Tomas")))
                .andExpect(jsonPath("$.participantes[0].arma").value("1D3"))
                .andExpect(jsonPath("$.deFora[*].motivo", contains("já está caído", "não está em jogo")));
        como(mestre, get(BASE, jogo.getId())).andExpect(jsonPath("$.total").value(0));

        lutar(corpo);
        assertThat(vida(grub)).isEqualTo(20);
        assertThat(vida(tomas)).isEqualTo(20);

        previa(pedido(lado("A", grub), lado("B", grub))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Grúb está nos dois lados. Tire de um."));
        previa(pedido(lado("Vazio", caido), lado("B", grub))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("O lado Vazio não tem ninguém de pé."));
        jdbc.update("UPDATE fichas SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", morto);
        previa(corpo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Escolha só NPCs deste jogo."));
    }

    @Test
    @DisplayName("Magias saem da essência; físico e empate não têm; lutar e aplicar não a gastam")
    void magias() throws Exception {
        bonus(grub, "BBM", 9);
        essencia(grub, 10, 10);
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magico").value(true))
                .andExpect(jsonPath("$.participantes[0].ataque").value(9))
                .andExpect(jsonPath("$.participantes[0].magias").value(2));
        essencia(grub, 9, 9);
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magias").value(3));
        essencia(grub, 9, 4);
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magias").value(1));
        essencia(grub, 9, 0);
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magias").value(0));
        essencia(grub, 9, 9);
        bonus(grub, "BBM", 6);
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magico").value(false))
                .andExpect(jsonPath("$.participantes[0].magias").value(0));

        bonus(grub, "BBM", 9);
        acao(lutar(umContraUm()), "aplicar").andExpect(status().isOk());
        assertThat(essenciaAtual(grub)).isEqualTo(9);
    }

    @Test
    @DisplayName("Essência desligada: o ataque mágico continua, sem a magia tirada da essência gravada")
    void essenciaDesligada() throws Exception {
        bonus(grub, "BBM", 9);
        essencia(grub, 9, 9);
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magias").value(3));

        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"ESSENCIA\":false}}"))
                .andExpect(status().isOk());
        // Desligar recalcula a ficha: repõe o que o teste injetou, com a essência gravada cheia
        sincronizar();
        bonus(grub, "BBM", 9);
        essencia(grub, 9, 9);

        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].magico").value(true))
                .andExpect(jsonPath("$.participantes[0].ataque").value(9))
                .andExpect(jsonPath("$.participantes[0].magias").value(0));
    }

    private FichaItem arma(Long fichaId, String nome, String propriedades, int[]... dados) {
        TipoItemConfig tipo = entityManager.createQuery("SELECT t FROM TipoItemConfig t WHERE t.jogo.id = :j "
                        + "AND t.categoria = :c ORDER BY t.id", TipoItemConfig.class)
                .setParameter("j", jogo.getId()).setParameter("c", CategoriaItem.ARMA)
                .setMaxResults(1).getSingleResult();
        RaridadeItemConfig raridade = entityManager.createQuery(
                        "SELECT r FROM RaridadeItemConfig r WHERE r.jogo.id = :j ORDER BY r.id", RaridadeItemConfig.class)
                .setParameter("j", jogo.getId()).setMaxResults(1).getSingleResult();
        ItemConfig config = ItemConfig.builder().jogo(tipo.getJogo()).nome(nome).tipo(tipo).raridade(raridade)
                .peso(BigDecimal.ONE).nivelMinimo(1).ordemExibicao(900).propriedades(propriedades).build();
        for (int[] d : dados) {
            config.getEfeitos().add(ItemEfeito.builder().itemConfig(config).tipoEfeito(TipoItemEfeito.EFEITO_DADO)
                    .dadoQuantidade(d[0] == 0 ? null : d[0]).dadoFaces(d[1]).build());
        }
        entityManager.persist(config);
        FichaItem item = FichaItem.builder().ficha(entityManager.getReference(Ficha.class, fichaId))
                .itemConfig(config).nome(nome).equipado(true).duracaoAtual(5).build();
        entityManager.persist(item);
        sincronizar();
        return item;
    }

    private void esperarArma(String texto) throws Exception {
        previa(umContraUm()).andExpect(jsonPath("$.participantes[0].arma").value(texto));
    }

    @Test
    @DisplayName("Arma por efeito, por texto, sem dado, a de maior média, e quebrada só com desgaste")
    void armas() throws Exception {
        arma(grub, "Bastão", "pesado");
        esperarArma("1D3");
        arma(grub, "Faca", "corte 1d4");
        esperarArma("1D4");
        FichaItem machado = arma(grub, "Machado", "d100 decorativo", new int[]{0, 6}, new int[]{2, 4});
        esperarArma("1D6 + 2D4");

        jdbc.update("UPDATE ficha_itens SET duracao_atual = 0 WHERE id = ?", machado.getId());
        esperarArma("1D4");
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"DURABILIDADE\":false}}"))
                .andExpect(status().isOk());
        esperarArma("1D6 + 2D4");
    }

    @Test
    @DisplayName("Aplicar tira a perda uma vez, depois de cura; desfazer devolve")
    void aplicarEDesfazer() throws Exception {
        Long id = lutar(umContraUm());
        var detalhe = como(mestre, get(BASE + "/{id}", jogo.getId(), id));
        int doGrub = perda(ler(detalhe, "$.participantes[0].vidaDepois"));
        int doTomas = perda(ler(detalhe, "$.participantes[1].vidaDepois"));
        assertThat(doGrub + doTomas).isPositive();
        // Mudança feita depois da luta: continua valendo
        jdbc.update("UPDATE ficha_vida SET vida_atual = 25, vida_total = 30, teto = 30 WHERE ficha_id = ?", grub);

        acao(id, "aplicar").andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APLICADO"))
                .andExpect(jsonPath("$.aplicadoPor").value("Mestre Contrato"))
                .andExpect(jsonPath("$.naoMudaram", empty()));
        assertThat(vida(grub)).isEqualTo(25 - doGrub);
        assertThat(vida(tomas)).isEqualTo(20 - doTomas);
        acao(id, "aplicar").andExpect(status().isOk());
        assertThat(vida(grub)).isEqualTo(25 - doGrub);

        acao(id, "desfazer").andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("DESFEITO"));
        assertThat(vida(grub)).isEqualTo(25);
        assertThat(vida(tomas)).isEqualTo(20);
        acao(id, "aplicar").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Este resultado já foi desfeito. Role de novo."));
    }

    @Test
    @DisplayName("Ficha excluída volta em naoMudaram; editar o NPC não muda o histórico")
    void historicoEExcluida() throws Exception {
        List<Long> a = new ArrayList<>(List.of(grub, npc("Um"), npc("Dois")));
        List<Long> b = new ArrayList<>(List.of(tomas, npc("Três"), npc("Quatro")));
        Long id = lutar(pedido(lado("Goblins", a.toArray(Long[]::new)), lado("Guardas", b.toArray(Long[]::new))));
        String antes = como(mestre, get(BASE + "/{id}", jogo.getId(), id)).andReturn().getResponse()
                .getContentAsString();
        List<Number> perderam = com.jayway.jsonpath.JsonPath.read(antes,
                "$.participantes[?(@.vidaDepois < @.vidaAntes)].fichaId");
        Long excluido = perderam.getFirst().longValue();
        sincronizar();
        jdbc.update("UPDATE fichas SET nome = 'Outro' WHERE id = ?", grub);
        jdbc.update("UPDATE ficha_vida SET vida_total = 99 WHERE ficha_id = ?", grub);
        jdbc.update("UPDATE fichas SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", excluido);

        como(mestre, get(BASE + "/{id}", jogo.getId(), id)).andExpect(
                jsonPath("$.participantes[*].nome",
                        contains("Grúb", "Um", "Dois", "Tomas", "Três", "Quatro")))
                .andExpect(jsonPath("$.participantes[0].vidaTotal").value(20));
        acao(id, "aplicar").andExpect(status().isOk())
                .andExpect(jsonPath("$.naoMudaram[*].motivo", hasItem("não existe mais")));
    }

    @Test
    @DisplayName("Busca sem acento por lado e NPC; % não acha tudo; lista e relato em páginas; apagar")
    void buscaEPaginas() throws Exception {
        Long id = lutar(umContraUm());
        for (int i = 0; i < 20; i++) {
            lutar(pedido(lado("Outros", grub), lado("B", tomas)));
        }
        for (String busca : List.of("grub", "GOBLINS", "goblíns")) {
            como(mestre, get(BASE, jogo.getId()).param("busca", busca))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(busca.equals("grub") ? 21 : 1));
        }
        como(mestre, get(BASE, jogo.getId()).param("busca", "%")).andExpect(jsonPath("$.total").value(0));
        como(mestre, get(BASE, jogo.getId())).andExpect(jsonPath("$.itens.length()").value(20))
                .andExpect(jsonPath("$.total").value(21));
        como(mestre, get(BASE, jogo.getId()).param("pagina", "1"))
                .andExpect(jsonPath("$.itens[*].id", contains(id.intValue())));

        Number total = ler(como(mestre, get(BASE + "/{id}/relato", jogo.getId(), id)), "$.total");
        assertThat(total.intValue()).isPositive();
        como(mestre, get(BASE + "/{id}/relato", jogo.getId(), id))
                .andExpect(jsonPath("$.lances.length()").value(Math.min(50, total.intValue())))
                .andExpect(jsonPath("$.lances[0].rodada").value(1));
        como(mestre, get(BASE + "/{id}/relato", jogo.getId(), id).param("pagina", "99"))
                .andExpect(jsonPath("$.lances", empty()));

        como(mestre, delete(BASE + "/{id}", jogo.getId(), id)).andExpect(status().isNoContent());
        como(mestre, get(BASE + "/{id}", jogo.getId(), id)).andExpect(status().isNotFound());
    }

    private static final String SEM_ATAQUE_MAGICO = "{\"iniciativa\":\"ini\",\"ataqueFisico\":\"BBA\","
            + "\"ataqueMagico\":null,\"defesas\":[\"BLO\"],\"reducaoFisica\":null,\"reducaoMagica\":\"SAB\","
            + "\"superSucesso\":true,\"erroFatal\":true,\"rodadas\":10,\"preparoMagia\":1,\"dadoMagia\":10}";

    @Test
    @DisplayName("Bônus apagado recusa com o nome do campo; exportar, importar e duplicar levam as regras")
    void regras() throws Exception {
        como(mestre, get(BASE + "/config", jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.config.iniciativa").value("INI"))
                .andExpect(jsonPath("$.faltando", empty()));
        como(mestre, put(BASE + "/config", jogo.getId()).content(SEM_ATAQUE_MAGICO.replace("BBA", "XXX")))
                .andExpect(status().isBadRequest());
        jdbc.update("UPDATE bonus_config SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = ? AND sigla = 'INI'",
                jogo.getId());
        como(mestre, get(BASE + "/config", jogo.getId()))
                .andExpect(jsonPath("$.faltando", contains("iniciativa")));
        previa(umContraUm()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Escolha de novo nas Regras do jogo: Iniciativa."));

        como(mestre, put(BASE + "/config", jogo.getId()).content(SEM_ATAQUE_MAGICO.replace("\"ini\"", "\"REF\"")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.faltando", empty()));
        previa(umContraUm()).andExpect(status().isOk());

        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andReturn().getResponse().getContentAsString();
        Jogo destino = criarJogo(mestre, "Destino");
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        como(mestre, get(BASE + "/config", destino.getId())).andExpect(jsonPath("$.config.rodadas").value(10));

        String antigo = com.jayway.jsonpath.JsonPath.parse(arquivo).delete("$.regras.conflito").jsonString();
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(antigo))
                .andExpect(status().is2xxSuccessful());
        como(mestre, get(BASE + "/config", destino.getId())).andExpect(jsonPath("$.config.rodadas").value(10));

        Number copia = ler(como(mestre, post("/api/v1/jogos/{id}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia do conflito\"}")).andExpect(status().is2xxSuccessful()),
                "$.jogoId");
        como(mestre, get(BASE + "/config", copia.longValue())).andExpect(jsonPath("$.config.rodadas").value(10));
    }

    @Test
    @DisplayName("Limite da diferença: regra sem o campo lê 10, 0 desliga e 101 é recusado")
    void limiteDaDiferenca() throws Exception {
        como(mestre, put(BASE + "/config", jogo.getId()).content(SEM_ATAQUE_MAGICO)).andExpect(status().isOk())
                .andExpect(jsonPath("$.config.limiteDiferenca").value(10));
        sincronizar();
        jdbc.update("UPDATE regras_jogo SET conflito = REPLACE(conflito, ',\"limiteDiferenca\":10', '') "
                + "WHERE jogo_id = ?", jogo.getId());
        como(mestre, get(BASE + "/config", jogo.getId())).andExpect(jsonPath("$.config.limiteDiferenca").value(10));

        String comLimite = SEM_ATAQUE_MAGICO.replace("\"dadoMagia\":10}", "\"dadoMagia\":10,\"limiteDiferenca\":%d}");
        como(mestre, put(BASE + "/config", jogo.getId()).content(comLimite.formatted(0))).andExpect(status().isOk())
                .andExpect(jsonPath("$.config.limiteDiferenca").value(0));
        como(mestre, put(BASE + "/config", jogo.getId()).content(comLimite.formatted(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("O limite da diferença vai de 0 a 100; 0 desliga."));
    }

    @Test
    @DisplayName("Parte desligada recusa lutar, aplicar e gravar regras; ler e desfazer continuam")
    void parteDesligada() throws Exception {
        Long aplicado = lutar(umContraUm());
        acao(aplicado, "aplicar").andExpect(status().isOk());
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 20 WHERE ficha_id IN (?, ?)", grub, tomas);
        Long novo = lutar(umContraUm());
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"partes\":{\"CONFLITO\":false}}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.partes.CONFLITO").value(false));

        for (ResultActions recusa : List.of(previa(umContraUm()),
                como(mestre, post(BASE, jogo.getId()).content(umContraUm())),
                acao(novo, "aplicar"),
                como(mestre, put(BASE + "/config", jogo.getId()).content(SEM_ATAQUE_MAGICO)))) {
            recusa.andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.message").value("Os conflitos estão desligados neste jogo."));
        }
        como(mestre, get(BASE + "/{id}", jogo.getId(), aplicado)).andExpect(status().isOk());
        acao(aplicado, "desfazer").andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("DESFEITO"));
    }

    @Test
    @DisplayName("Jogador e Mestre de outro jogo: 403; conflito de outro jogo: 404")
    void acessos() throws Exception {
        Long id = lutar(umContraUm());
        var outroMestre = criarUsuario("Outro Mestre", "MESTRE");
        Jogo outro = criarJogo(outroMestre, "Jogo do outro");

        for (var quem : List.of(jogador, outroMestre)) {
            for (var p : List.of(post(BASE + "/previa", jogo.getId()).content(umContraUm()),
                    post(BASE, jogo.getId()).content(umContraUm()), get(BASE, jogo.getId()),
                    get(BASE + "/{id}", jogo.getId(), id), get(BASE + "/{id}/relato", jogo.getId(), id),
                    post(BASE + "/{id}/aplicar", jogo.getId(), id), post(BASE + "/{id}/desfazer", jogo.getId(), id),
                    delete(BASE + "/{id}", jogo.getId(), id), get(BASE + "/config", jogo.getId()),
                    put(BASE + "/config", jogo.getId()).content(SEM_ATAQUE_MAGICO))) {
                como(quem, p).andExpect(status().isForbidden());
            }
        }
        como(outroMestre, get(BASE + "/{id}", outro.getId(), id)).andExpect(status().isNotFound());
        como(outroMestre, post(BASE + "/{id}/aplicar", outro.getId(), id)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("20 contra 20 custa as mesmas consultas que 1 contra 1")
    void consultasNaoCrescem() throws Exception {
        List<Long> a = new ArrayList<>(List.of(grub));
        List<Long> b = new ArrayList<>(List.of(tomas));
        arma(grub, "Faca", "1d4");
        arma(tomas, "Espada", "1d8");
        long um = consultas(umContraUm());
        for (int i = 0; i < 19; i++) {
            a.add(npc("A" + i));
            b.add(npc("B" + i));
            arma(a.getLast(), "Arma A" + i, "1d4");
            arma(b.getLast(), "Arma B" + i, "1d6");
        }

        assertThat(consultas(pedido(lado("A", a.toArray(Long[]::new)), lado("B", b.toArray(Long[]::new)))))
                .isEqualTo(um);
    }

    private long consultas(String corpo) throws Exception {
        Statistics estatisticas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        sincronizar();
        estatisticas.clear();
        previa(corpo).andExpect(status().isOk());
        return estatisticas.getPrepareStatementCount();
    }
}
