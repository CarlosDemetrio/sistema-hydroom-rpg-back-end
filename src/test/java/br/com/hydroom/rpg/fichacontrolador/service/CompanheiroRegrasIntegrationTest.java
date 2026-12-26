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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Regras dos companheiros: ligar, evolução e limite")
class CompanheiroRegrasIntegrationTest extends ContratoMvcTestBase {

    private static final String REGRAS = "/api/v1/jogos/{j}/regras";
    private static final String DESLIGADOS = "Os companheiros estão desligados neste jogo.";

    @MockitoSpyBean private RecalculoFichasService recalculo;

    private Long kael;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        kael = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":" + jogo.getId() + ",\"nome\":\"Kael\",\"jogadorId\":" + jogador.getId() + "}",
                jogo.getId());
        mudarStatus(kael, FichaStatus.ATIVA);
        darXp(kael, 6000).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sem regras gravadas: ligados, no nível do dono e sem limite")
    void padrao() throws Exception {
        Map<String, Object> regras = regras(jogo);

        assertThat(regras).containsEntry("evolucaoCompanheiro", "NIVEL_DO_DONO")
                .containsEntry("limiteCompanheiros", null);
        assertThat((Boolean) JsonPath.read(regras, "$.partes.COMPANHEIROS")).isTrue();
        companheiro(kael, "Íris");
        companheiro(kael, "Nala");
    }

    @Test
    @DisplayName("Desligar esconde e recusa criar e duplicar; a ficha abre; religar traz com o nível em dia")
    void desligar() throws Exception {
        Long iris = companheiro(kael, "Íris");

        ligar(false);

        assertThat(listar()).isEmpty();
        recusa(pedirCompanheiro(kael, "Nala"), DESLIGADOS);
        recusa(duplicar(iris), DESLIGADOS);
        como(jogador, get("/api/v1/fichas/{f}", iris)).andExpect(status().isOk());
        darXp(kael, 100_000).andExpect(status().isOk());

        ligar(true);

        assertThat(listar()).containsExactly(iris.intValue());
        assertThat(nivel(iris)).isEqualTo(nivel(kael)).isGreaterThan(3);
    }

    @Test
    @DisplayName("Limite 1 recusa o segundo e a cópia, aceita depois que o primeiro morre e baixar não tira")
    void limite() throws Exception {
        Long iris = companheiro(kael, "Íris");
        Long nala = companheiro(kael, "Nala");
        gravar("{\"limiteCompanheiros\":1}").andExpect(status().isOk());

        assertThat(listar()).containsExactlyInAnyOrder(iris.intValue(), nala.intValue());
        String cheio = "Este personagem já tem o máximo de companheiros (1).";
        recusa(pedirCompanheiro(kael, "Sol"), cheio);
        recusa(duplicar(iris), cheio);

        mudarStatus(iris, FichaStatus.MORTA);
        mudarStatus(nala, FichaStatus.ABANDONADA);

        companheiro(kael, "Sol");
        recusa(duplicar(iris), cheio);
    }

    @Test
    @DisplayName("Limite fora de 0 a 20 é recusado sem gravar nada; 0 tira o limite")
    void limiteInvalido() throws Exception {
        gravar("{\"limiteCompanheiros\":20}").andExpect(status().isOk());

        for (int fora : new int[]{21, -1}) {
            recusa(gravar("{\"limiteCompanheiros\":" + fora + ",\"evolucaoCompanheiro\":\"XP_PROPRIO\"}"),
                    "Escolha um limite de 1 a 20.");
        }
        assertThat(regras(jogo)).containsEntry("limiteCompanheiros", 20)
                .containsEntry("evolucaoCompanheiro", "NIVEL_DO_DONO");

        gravar("{\"limiteCompanheiros\":0}").andExpect(status().isOk());

        assertThat(regras(jogo)).containsEntry("limiteCompanheiros", null);
    }

    @Test
    @DisplayName("XP próprio aceita XP direto, não acompanha nem na cópia; voltar ao nível do dono iguala")
    void xpProprio() throws Exception {
        Long iris = companheiro(kael, "Íris");
        gravar("{\"evolucaoCompanheiro\":\"XP_PROPRIO\"}").andExpect(status().isOk());
        assertThat(xp(iris)).isEqualTo(6000);

        darXp(iris, 100).andExpect(status().isOk());
        darXp(kael, 100_000).andExpect(status().isOk());

        assertThat(xp(iris)).isEqualTo(6100);
        Number copia = ler(duplicar(iris).andExpect(status().isCreated()), "$.fichaId");
        assertThat(xp(copia.longValue())).isEqualTo(6100);

        gravar("{\"evolucaoCompanheiro\":\"NIVEL_DO_DONO\"}").andExpect(status().isOk());

        for (Long companheiro : List.of(iris, copia.longValue())) {
            assertThat(xp(companheiro)).isEqualTo(xp(kael)).isEqualTo(106_000);
            assertThat(nivel(companheiro)).isEqualTo(nivel(kael));
        }
        recusa(darXp(iris, 1), "Este companheiro acompanha o nível do dono.");
    }

    @Test
    @DisplayName("Nenhuma dessas mudanças recalcula o jogo; o efeito conta os companheiros em jogo")
    void semRecalculo() throws Exception {
        Long iris = companheiro(kael, "Íris");
        companheiro(kael, "Nala");
        mudarStatus(iris, FichaStatus.MORTA);

        Map<String, Object> efeito = ler(como(mestre,
                get(REGRAS + "/efeito?parte=COMPANHEIROS", jogo.getId())), "$");
        assertThat(efeito).containsEntry("personagens", 1)
                .containsEntry("mensagem", "1 companheiro em jogo. Os companheiros somem das telas "
                        + "e continuam guardados.");

        ligar(false);
        ligar(true);
        gravar("{\"evolucaoCompanheiro\":\"XP_PROPRIO\",\"limiteCompanheiros\":2}").andExpect(status().isOk());
        gravar("{\"evolucaoCompanheiro\":\"NIVEL_DO_DONO\",\"limiteCompanheiros\":0}").andExpect(status().isOk());

        verify(recalculo, never()).recalcular(any());
        verify(recalculo, never()).recalcularRefazendoNivel(any());
    }

    @Test
    @DisplayName("Jogador não muda as regras")
    void jogadorNaoAltera() throws Exception {
        como(jogador, put(REGRAS, jogo.getId()).content("{\"limiteCompanheiros\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Duplicar e importar levam as escolhas; arquivo antigo não muda nada")
    void duplicarEExportar() throws Exception {
        gravar("{\"evolucaoCompanheiro\":\"XP_PROPRIO\",\"limiteCompanheiros\":3,"
                + "\"partes\":{\"COMPANHEIROS\":false}}").andExpect(status().isOk());

        Number copia = ler(como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia das regras\"}")).andExpect(status().isCreated()), "$.jogoId");
        Map<String, Object> daCopia = ler(como(mestre, get(REGRAS, copia)), "$");
        assertThat(daCopia).containsEntry("evolucaoCompanheiro", "XP_PROPRIO").containsEntry("limiteCompanheiros", 3);
        assertThat((Boolean) JsonPath.read(daCopia, "$.partes.COMPANHEIROS")).isFalse();

        String arquivo = exportar(jogo);
        Jogo destino = criarJogo(mestre, "Destino " + jogo.getId());
        importar(destino, arquivo);
        assertThat(regras(destino)).containsEntry("evolucaoCompanheiro", "XP_PROPRIO")
                .containsEntry("limiteCompanheiros", 3);

        String antigo = JsonPath.parse(arquivo).delete("$.regras.evolucaoCompanheiro")
                .delete("$.regras.limiteCompanheiros").jsonString();
        importar(destino, antigo);
        assertThat(regras(destino)).containsEntry("evolucaoCompanheiro", "XP_PROPRIO")
                .containsEntry("limiteCompanheiros", 3);

        // Sem limite no arquivo sai como 0, e tira o do destino
        gravar("{\"limiteCompanheiros\":0}").andExpect(status().isOk());
        String semLimite = exportar(jogo);
        assertThat((Integer) JsonPath.read(semLimite, "$.regras.limiteCompanheiros")).isZero();
        importar(destino, semLimite);
        assertThat(regras(destino)).containsEntry("limiteCompanheiros", null);
    }

    // ==================== apoio ====================

    private ResultActions gravar(String json) throws Exception {
        return como(mestre, put(REGRAS, jogo.getId()).content(json));
    }

    private void ligar(boolean ligada) throws Exception {
        gravar("{\"partes\":{\"COMPANHEIROS\":" + ligada + "}}").andExpect(status().isOk());
    }

    private Map<String, Object> regras(Jogo alvo) throws Exception {
        return ler(como(mestre, get(REGRAS, alvo.getId())).andExpect(status().isOk()), "$");
    }

    private String exportar(Jogo alvo) throws Exception {
        return como(mestre, get("/api/v1/jogos/{j}/config/export", alvo.getId())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private void importar(Jogo alvo, String arquivo) throws Exception {
        como(mestre, post("/api/v1/jogos/{j}/config/import", alvo.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
    }

    private static void recusa(ResultActions resposta, String mensagem) throws Exception {
        resposta.andExpect(status().isUnprocessableEntity());
        assertThat(resposta.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).contains(mensagem);
    }

    private ResultActions pedirCompanheiro(Long dono, String nome) throws Exception {
        return como(mestre, post("/api/v1/fichas/{f}/companheiros", dono)
                .content("{\"nome\":\"" + nome + "\",\"tipo\":\"Águia\"}"));
    }

    private Long companheiro(Long dono, String nome) throws Exception {
        return ((Number) ler(pedirCompanheiro(dono, nome).andExpect(status().isCreated()), "$.id")).longValue();
    }

    private ResultActions duplicar(Long ficha) throws Exception {
        return como(mestre, post("/api/v1/fichas/{f}/duplicar", ficha).content("{\"novoNome\":\"Cópia\"}"));
    }

    private ResultActions darXp(Long ficha, long xp) throws Exception {
        return como(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":" + xp + "}"));
    }

    private List<Integer> listar() throws Exception {
        return ler(como(jogador, get("/api/v1/jogos/{j}/companheiros", jogo.getId()))
                .andExpect(status().isOk()), "$[*].id");
    }

    private void mudarStatus(Long ficha, FichaStatus situacao) {
        sincronizar();
        entityManager.find(Ficha.class, ficha).setStatus(situacao);
        sincronizar();
    }

    private long xp(Long ficha) {
        sincronizar();
        return entityManager.find(Ficha.class, ficha).getXp();
    }

    private int nivel(Long ficha) {
        sincronizar();
        return entityManager.find(Ficha.class, ficha).getNivel();
    }
}
