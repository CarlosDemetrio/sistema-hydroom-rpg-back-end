package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.ContratoMvcTestBase;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Companheiro criado a partir de um modelo")
class CompanheiroModeloUsoIntegrationTest extends ContratoMvcTestBase {

    private static final String MODELOS = "/api/v1/configuracoes/companheiro-modelos";

    @Autowired private JdbcTemplate jdbc;
    @Autowired private RecalculoFichasService recalculoService;

    private Long forca;
    private Long modelo;
    private Long kael;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        forca = atributo(jogo, "Força");
        modelo = criarModelo(jogo, "Lobo", 6, 2);
        kael = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Kael\",\"jogadorId\":" + jogador.getId() + "}",
                jogo.getId());
        sincronizar();
        entityManager.find(Ficha.class, kael).setStatus(FichaStatus.ATIVA);
        darXp(kael, xpDoNivel(3)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Nasce no nível do dono, cresce quando o dono sobe e encolhe na correção")
    void cresceComODono() throws Exception {
        Long lobo = doModelo("");

        assertThat(texto("tipo_companheiro", lobo)).isEqualTo("Lobo");
        assertThat(forca(lobo)).isEqualTo(10);

        darXp(kael, xpDoNivel(5) - xpDoNivel(3)).andExpect(status().isOk());
        assertThat(forca(lobo)).isEqualTo(14);

        corrigir(kael, xpDoNivel(4) - xpDoNivel(5));
        assertThat(forca(lobo)).isEqualTo(12);
    }

    @Test
    @DisplayName("Ajuste à mão sobrevive a subir; editar o XP pela ficha também faz crescer")
    void ajusteAMao() throws Exception {
        Long lobo = doModelo("");
        jdbc.update("UPDATE ficha_atributos SET nivel = nivel + 3 WHERE ficha_id = ? AND atributo_config_id = ?",
                lobo, forca);
        entityManager.clear();

        como(mestre, put("/api/v1/fichas/{f}", kael).content("{\"xp\":" + xpDoNivel(4) + "}"))
                .andExpect(status().isOk());

        assertThat(forca(lobo)).isEqualTo(15);
    }

    @Test
    @DisplayName("Atributo e tipo enviados valem no lugar do modelo")
    void enviadoVence() throws Exception {
        Long lobo = doModelo(",\"tipo\":\"Alfa\",\"atributos\":[{\"atributoConfigId\":" + forca + ",\"base\":20}]");

        assertThat(texto("tipo_companheiro", lobo)).isEqualTo("Alfa");
        assertThat(forca(lobo)).isEqualTo(24);
    }

    @Test
    @DisplayName("Sem modelo o tipo continua obrigatório; modelo de outro jogo é recusado")
    void recusas() throws Exception {
        pedir("{\"nome\":\"Sol\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipo").value("Informe o tipo do companheiro"));

        Jogo outro = criarJogo(mestre, "Outro " + jogo.getId());
        Long alheio = criarModelo(outro, "Urso", 1, 1);
        pedir("{\"nome\":\"Sol\",\"modeloId\":" + alheio + "}").andExpect(status().isNotFound());

        como(mestre, post(MODELOS).content(corpo(jogo, "Gato", forca, 1, 21))).andExpect(status().isBadRequest());
        como(mestre, post(MODELOS).content(corpo(jogo, "Gato", forca, -1, 1))).andExpect(status().isBadRequest());
        como(mestre, post(MODELOS).content(corpo(jogo, "Gato", forca, 10_000, 1))).andExpect(status().isBadRequest());
        como(mestre, post(MODELOS).content(corpo(jogo, "Gato", forca, 9999, 1))).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Mudar o modelo vale dos próximos níveis; excluir não mexe em quem existe")
    void mudarEExcluir() throws Exception {
        Long lobo = doModelo("");

        como(mestre, put(MODELOS + "/{id}", modelo).content(
                "{\"valoresAtributo\":[{\"atributoId\":" + forca + ",\"valorBase\":50,\"porNivel\":5}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valoresAtributo[0].porNivel").value(5));
        assertThat(forca(lobo)).isEqualTo(10);

        darXp(kael, xpDoNivel(4) - xpDoNivel(3)).andExpect(status().isOk());
        assertThat(forca(lobo)).isEqualTo(15);

        como(mestre, delete(MODELOS + "/{id}", modelo)).andExpect(status().isNoContent());
        darXp(kael, xpDoNivel(5) - xpDoNivel(4)).andExpect(status().isOk());
        assertThat(forca(lobo)).isEqualTo(15);
    }

    @Test
    @DisplayName("XP próprio e mudança na tabela de níveis também fazem crescer; a cópia leva o modelo")
    void xpProprioTabelaECopia() throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"evolucaoCompanheiro\":\"XP_PROPRIO\"}")).andExpect(status().isOk());
        Long lobo = doModelo("");

        darXp(lobo, xpDoNivel(4) - xpDoNivel(3)).andExpect(status().isOk());
        assertThat(forca(lobo)).isEqualTo(12);

        jdbc.update("UPDATE niveis_config SET xp_necessaria = ? WHERE jogo_id = ? AND nivel = 4",
                xpDoNivel(4) + 1, jogo.getId());
        entityManager.clear();
        recalculoService.recalcularRefazendoNivel(jogo.getId());
        assertThat(forca(lobo)).isEqualTo(10);

        Long copia = ((Number) ler(como(mestre, post("/api/v1/fichas/{f}/duplicar", lobo)
                .content("{\"novoNome\":\"Cópia\"}")).andExpect(status().isCreated()), "$.fichaId")).longValue();
        sincronizar();
        assertThat(jdbc.queryForObject("SELECT modelo_companheiro_id FROM fichas WHERE id = ?", Long.class, copia))
                .isEqualTo(modelo);
    }

    @Test
    @DisplayName("A cópia de um companheiro morto cresce até o nível do dono")
    void copiaDeMorto() throws Exception {
        copiaCresce(FichaStatus.MORTA);
    }

    @Test
    @DisplayName("A cópia de um companheiro abandonado cresce até o nível do dono")
    void copiaDeAbandonado() throws Exception {
        copiaCresce(FichaStatus.ABANDONADA);
    }

    private void copiaCresce(FichaStatus situacao) throws Exception {
        Long lobo = doModelo("");
        sincronizar();
        entityManager.find(Ficha.class, lobo).setStatus(situacao);
        darXp(kael, xpDoNivel(5) - xpDoNivel(3)).andExpect(status().isOk());

        Long copia = ((Number) ler(como(mestre, post("/api/v1/fichas/{f}/duplicar", lobo)
                .content("{\"novoNome\":\"De volta\"}")).andExpect(status().isCreated()), "$.fichaId")).longValue();

        assertThat(forca(copia)).isEqualTo(14);
        assertThat(forca(lobo)).isEqualTo(10);
    }

    @Test
    @DisplayName("Jogador recebe 403 em toda rota de modelos")
    void jogadorNaoVe() throws Exception {
        String um = MODELOS + "/" + modelo;
        for (String[] rota : new String[][]{{"GET", MODELOS + "?jogoId=" + jogo.getId()}, {"GET", um},
                {"POST", MODELOS}, {"PUT", um}, {"DELETE", um}}) {
            var pedido = request(HttpMethod.valueOf(rota[0]), rota[1]);
            if (rota[0].equals("POST")) pedido.content(corpo(jogo, "Urso", forca, 1, 1));
            if (rota[0].equals("PUT")) pedido.content("{}");
            como(jogador, pedido).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("Duplicar o jogo, exportar e importar levam os modelos; arquivo antigo importa sem eles")
    void copiaDoJogoEArquivo() throws Exception {
        Number copia = ler(como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia dos modelos\"}")).andExpect(status().isCreated()), "$.jogoId");
        como(mestre, get(MODELOS + "?jogoId=" + copia))
                .andExpect(jsonPath("$[0].nome").value("Lobo"))
                .andExpect(jsonPath("$[0].valoresAtributo[0].porNivel").value(2));

        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Jogo destino = criarJogo(mestre, "Destino " + jogo.getId());
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId())
                .content(JsonPath.parse(arquivo).delete("$.modelosCompanheiro").jsonString()))
                .andExpect(status().is2xxSuccessful());
        como(mestre, get(MODELOS + "?jogoId=" + destino.getId())).andExpect(jsonPath("$.length()").value(0));

        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        como(mestre, get(MODELOS + "?jogoId=" + destino.getId()))
                .andExpect(jsonPath("$[0].valoresAtributo[0].valorBase").value(6))
                .andExpect(jsonPath("$[0].valoresAtributo[0].atributoNome").value("Força"));
    }

    @Test
    @DisplayName("Excluir um atributo usado no modelo tira o atributo do modelo")
    void excluirAtributo() throws Exception {
        Long novo = criarEObterId("/api/v1/configuracoes/atributos",
                "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Faro\",\"abreviacao\":\"FAR\",\"ordemExibicao\":50}");
        Long urso = criarEObterId(MODELOS, corpo(jogo, "Urso", novo, 3, 1));

        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", novo)).andExpect(status().isNoContent());

        como(mestre, get(MODELOS + "/{id}", urso)).andExpect(jsonPath("$.valoresAtributo.length()").value(0));
    }

    // ==================== apoio ====================

    private static String corpo(Jogo alvo, String nome, Long atributo, int base, int porNivel) {
        return ("{\"jogoId\":%d,\"nome\":\"%s\",\"ordemExibicao\":1,\"valoresAtributo\":"
                + "[{\"atributoId\":%d,\"valorBase\":%d,\"porNivel\":%d}]}")
                .formatted(alvo.getId(), nome, atributo, base, porNivel);
    }

    private Long criarModelo(Jogo alvo, String nome, int base, int porNivel) throws Exception {
        return criarEObterId(MODELOS, corpo(alvo, nome, atributo(alvo, "Força"), base, porNivel));
    }

    private Long atributo(Jogo alvo, String nome) {
        sincronizar();
        return jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND nome = ?",
                Long.class, alvo.getId(), nome);
    }

    private ResultActions pedir(String json) throws Exception {
        return como(mestre, post("/api/v1/fichas/{f}/companheiros", kael).content(json));
    }

    private Long doModelo(String extra) throws Exception {
        return ((Number) ler(pedir("{\"nome\":\"Presa\",\"modeloId\":" + modelo + extra + "}")
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    private ResultActions darXp(Long ficha, long xp) throws Exception {
        return como(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":" + xp + "}"));
    }

    private void corrigir(Long ficha, long delta) throws Exception {
        como(mestre, post("/api/v1/fichas/{f}/xp/correcoes", ficha)
                .content("{\"xp\":" + delta + ",\"motivo\":\"ajuste\"}")).andExpect(status().is2xxSuccessful());
    }

    private long xpDoNivel(int nivel) {
        sincronizar();
        return jdbc.queryForObject("SELECT xp_necessaria FROM niveis_config WHERE jogo_id = ? AND nivel = ?",
                Long.class, jogo.getId(), nivel);
    }

    private String texto(String coluna, Long ficha) {
        sincronizar();
        return jdbc.queryForObject("SELECT " + coluna + " FROM fichas WHERE id = ?", String.class, ficha);
    }

    /** Valor base mais o que veio dos níveis. */
    private int forca(Long ficha) {
        sincronizar();
        return jdbc.queryForObject(
                "SELECT base + nivel FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, ficha, forca);
    }
}
