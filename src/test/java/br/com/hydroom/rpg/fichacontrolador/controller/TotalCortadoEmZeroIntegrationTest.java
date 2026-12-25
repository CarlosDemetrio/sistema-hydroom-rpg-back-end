package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-44 - Total cortado em zero: conta e bruto")
@ExtendWith(OutputCaptureExtension.class)
class TotalCortadoEmZeroIntegrationTest extends ContratoMvcTestBase {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private FichaService fichaService;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemEfeitoRepository vantagemEfeitoRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private ItemEfeitoRepository itemEfeitoRepository;

    private Long ficha;
    private AtributoConfig forca;
    private BonusConfig bonus;

    @BeforeEach
    void criar() throws Exception {
        ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Azarado\"}".formatted(jogo.getId()), jogo.getId());
        forca = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "FOR".equals(a.getAbreviacao())).findFirst().orElseThrow();
        bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", ficha);
    }

    @Test
    @DisplayName("Ajuste do Mestre negativo: a conta fecha no zero e o bruto vem no resumo")
    void ajuste(CapturedOutput log) throws Exception {
        for (String alvo : List.of("\"alvo\":\"VIDA\"", "\"alvo\":\"ESSENCIA\"",
                "\"alvo\":\"ATRIBUTO\",\"alvoConfigId\":" + forca.getId(),
                "\"alvo\":\"BONUS\",\"alvoConfigId\":" + bonus.getId())) {
            como(mestre, post("/api/v1/fichas/{f}/ajustes", ficha)
                    .content("{%s,\"valor\":-999,\"nome\":\"Maldição\"}".formatted(alvo)))
                    .andExpect(status().isCreated());
        }

        conferir(log, "Maldição");
    }

    @Test
    @DisplayName("Desvantagem negativa: a conta fecha no zero e o bruto vem no resumo")
    void desvantagem(CapturedOutput log) throws Exception {
        VantagemConfig desvantagem = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.DESVANTAGEM).findFirst().orElseThrow();
        for (TipoEfeito tipo : List.of(TipoEfeito.BONUS_VIDA, TipoEfeito.BONUS_ESSENCIA,
                TipoEfeito.BONUS_ATRIBUTO, TipoEfeito.BONUS_DERIVADO)) {
            vantagemEfeitoRepository.save(VantagemEfeito.builder().vantagemConfig(desvantagem).tipoEfeito(tipo)
                    .atributoAlvo(tipo == TipoEfeito.BONUS_ATRIBUTO ? forca : null)
                    .bonusAlvo(tipo == TipoEfeito.BONUS_DERIVADO ? bonus : null)
                    .valorFixo(new BigDecimal("-999")).build());
        }
        fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(fichaRepository.findById(ficha).orElseThrow()).vantagemConfig(desvantagem)
                .nivelAtual(1).custoPago(0).origem(OrigemVantagem.JOGADOR).build());
        sincronizar();
        fichaService.recalcularFicha(ficha);

        conferir(log, desvantagem.getNome());
    }

    @Test
    @DisplayName("Item negativo: a conta fecha no zero e o bruto vem no resumo")
    void item(CapturedOutput log) throws Exception {
        ItemConfig modelo = itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        ItemConfig item = itemRepository.save(ItemConfig.builder().jogo(modelo.getJogo()).nome("Grilhão")
                .raridade(modelo.getRaridade()).tipo(modelo.getTipo()).peso(BigDecimal.ZERO).nivelMinimo(1).build());
        for (TipoItemEfeito tipo : List.of(TipoItemEfeito.BONUS_VIDA, TipoItemEfeito.BONUS_ESSENCIA,
                TipoItemEfeito.BONUS_ATRIBUTO, TipoItemEfeito.BONUS_DERIVADO)) {
            itemEfeitoRepository.save(ItemEfeito.builder().itemConfig(item).tipoEfeito(tipo)
                    .atributoAlvo(tipo == TipoItemEfeito.BONUS_ATRIBUTO ? forca : null)
                    .bonusAlvo(tipo == TipoItemEfeito.BONUS_DERIVADO ? bonus : null)
                    .valorFixo(-999).build());
        }
        como(mestre, post("/api/v1/fichas/{f}/itens", ficha)
                .content("{\"itemConfigId\":%d,\"quantidade\":1,\"forcarAdicao\":true}".formatted(item.getId())))
                .andExpect(status().isCreated());
        como(mestre, get("/api/v1/fichas/{f}/itens", ficha)).andExpect(status().isOk());
        Long linha = jdbc.queryForObject("SELECT id FROM ficha_itens WHERE ficha_id = ?", Long.class, ficha);
        if (!jdbc.queryForObject("SELECT equipado FROM ficha_itens WHERE id = ?", Boolean.class, linha)) {
            como(mestre, patch("/api/v1/fichas/{f}/itens/{i}/equipar", ficha, linha)).andExpect(status().isOk());
        }

        conferir(log, "Grilhão");
    }

    @Test
    @DisplayName("Sem corte, o bruto é o próprio total")
    void semCorte() throws Exception {
        String resumo = corpo(get("/api/v1/fichas/{f}/resumo", ficha));

        assertThat(JsonPath.<Integer>read(resumo, "$.vidaBruta"))
                .isEqualTo(JsonPath.<Integer>read(resumo, "$.vidaTotal"));
        assertThat(JsonPath.<Integer>read(resumo, "$.essenciaBruta"))
                .isEqualTo(JsonPath.<Integer>read(resumo, "$.essenciaTotal"));
    }

    @Test
    @DisplayName("NPC: o jogador que o vê não descobre quanto está abaixo de zero")
    void npcSoOMestreVeOCorte() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long npc = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Sombra\"}".formatted(jogo.getId()), jogo.getId());
        como(mestre, post("/api/v1/fichas/{f}/ajustes", npc)
                .content("{\"alvo\":\"VIDA\",\"valor\":-999,\"nome\":\"Maldição\"}"))
                .andExpect(status().isCreated());
        sincronizar();
        jdbc.update("INSERT INTO ficha_visibilidades (ficha_id, jogador_id, created_at, updated_at) "
                + "VALUES (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", npc, jogador.getId());

        String doJogador = como(jogador, get("/api/v1/fichas/{f}/resumo", npc)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Integer>read(doJogador, "$.vidaBruta")).isZero();
        assertThat(JsonPath.<Integer>read(corpo(get("/api/v1/fichas/{f}/resumo", npc)), "$.vidaBruta")).isNegative();
    }

    private void conferir(CapturedOutput log, String fonte) throws Exception {
        String resumo = corpo(get("/api/v1/fichas/{f}/resumo", ficha));

        for (String parte : List.of("vida", "essencia")) {
            Map<String, Object> numero = JsonPath.read(resumo, "$.origens." + parte);
            assertThat(numero.get("total")).as(parte).isEqualTo(0);
            assertThat(nomes(numero)).as(parte).anyMatch(n -> n.startsWith(fonte)).contains("Mínimo zero");
            assertThat(soma(numero)).as(parte).isZero();
            int corte = valor(numero, "Mínimo zero");
            assertThat(corte).isPositive();
            assertThat(JsonPath.<Integer>read(resumo, "$." + parte + "Bruta")).as(parte).isEqualTo(-corte);
        }
        List<Map<String, Object>> negativos = JsonPath.read(resumo,
                "$.origens.atributos[?(@.configId == " + forca.getId() + ")]");
        negativos.addAll(JsonPath.read(resumo, "$.origens.bonus[?(@.configId == " + bonus.getId() + ")]"));
        assertThat(negativos).hasSize(2).allSatisfy(numero -> {
            assertThat((Integer) numero.get("total")).isNegative();
            assertThat(soma(numero)).isEqualTo(numero.get("total"));
        });

        corpo(post("/api/v1/fichas/{f}/preview", ficha).content("{}"));
        assertThat(log.getAll()).doesNotContain("Origens não fecham");
    }

    private String corpo(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder pedido)
            throws Exception {
        return como(mestre, pedido).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> parcelas(Map<String, Object> numero) {
        return (List<Map<String, Object>>) numero.get("origens");
    }

    private static List<String> nomes(Map<String, Object> numero) {
        return parcelas(numero).stream().map(p -> (String) p.get("nome")).toList();
    }

    private static int soma(Map<String, Object> numero) {
        return parcelas(numero).stream().mapToInt(p -> (Integer) p.get("valor")).sum();
    }

    private static int valor(Map<String, Object> numero, String nome) {
        return parcelas(numero).stream().filter(p -> nome.equals(p.get("nome")))
                .mapToInt(p -> (Integer) p.get("valor")).sum();
    }
}
