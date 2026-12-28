package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-56 - Custo de vantagem: total ou por nível")
class CustoDeVantagemIntegrationTest extends ContratoMvcTestBase {

    private static final String REGRAS = "/api/v1/jogos/{j}/regras";

    @Autowired private VantagemConfigRepository vantagemRepository;

    @BeforeEach
    void darPontos() {
        entityManager.createQuery("update PontosVantagemConfig p set p.pontosGanhos = 100 "
                + "where p.jogo.id = :jogo and p.nivel = 1").setParameter("jogo", jogo.getId()).executeUpdate();
        sincronizar();
    }

    @Test
    @DisplayName("Fórmula '4' em três níveis: TOTAL cobra ao menos 1 por nível")
    void totalCobraSoADiferenca() throws Exception {
        modo("TOTAL");
        VantagemConfig vantagem = vantagem("Fixa", "4");
        Long ficha = ficha();

        Long linha = comprar(ficha, vantagem);
        subir(ficha, linha).andExpect(jsonPath("$.custoPago").value(5));
        subir(ficha, linha)
                .andExpect(jsonPath("$.nivelAtual").value(3))
                .andExpect(jsonPath("$.custoPago").value(6));
    }

    @Test
    @DisplayName("Fórmula '4' em três níveis: POR_NIVEL gasta 12, e a lista mostra o preço do nível")
    void porNivelCobraCadaNivel() throws Exception {
        modo("POR_NIVEL");
        VantagemConfig vantagem = vantagem("Fixa", "4");
        Long ficha = ficha();

        Long linha = comprar(ficha, vantagem);
        listar(ficha).andExpect(jsonPath("$[0].custoPago").value(4))
                .andExpect(jsonPath("$[0].custoProximoNivel").value(4));
        subir(ficha, linha).andExpect(jsonPath("$.custoPago").value(8));
        disponivel(ficha, vantagem, contains(4));
        subir(ficha, linha)
                .andExpect(jsonPath("$.custoPago").value(12))
                .andExpect(jsonPath("$.custoProximoNivel").value(4));
    }

    @Test
    @DisplayName("Comprou em TOTAL e sobe em POR_NIVEL: trocar não recalcula, e paga só o nível novo")
    void trocarOModoNaoMexeNoQueFoiPago() throws Exception {
        modo("TOTAL");
        VantagemConfig vantagem = vantagem("Crescente", "nivel_vantagem * 3");
        Long ficha = ficha();
        Long linha = comprar(ficha, vantagem);
        subir(ficha, linha).andExpect(jsonPath("$.custoPago").value(6));

        modo("POR_NIVEL");

        listar(ficha).andExpect(jsonPath("$[0].custoPago").value(6))
                .andExpect(jsonPath("$[0].custoProximoNivel").value(9));
        subir(ficha, linha).andExpect(jsonPath("$.custoPago").value(15));
    }

    @Test
    @DisplayName("12 pagos em POR_NIVEL, volta para TOTAL: subir não devolve pontos e cobra 1")
    void totalNuncaCobraMenosQueZero() throws Exception {
        modo("POR_NIVEL");
        VantagemConfig vantagem = vantagem("Fixa", "4");
        Long ficha = ficha();
        Long linha = comprar(ficha, vantagem);
        subir(ficha, linha);
        subir(ficha, linha).andExpect(jsonPath("$.custoPago").value(12));

        modo("TOTAL");

        listar(ficha).andExpect(jsonPath("$[0].custoProximoNivel").value(1));
        disponivel(ficha, vantagem, contains(1));
        subir(ficha, linha)
                .andExpect(jsonPath("$.nivelAtual").value(4))
                .andExpect(jsonPath("$.custoPago").value(13))
                .andExpect(jsonPath("$.custoProximoNivel").value(1));
    }

    @Test
    @DisplayName("POR_NIVEL: o saldo confere o preço do nível, e retirar devolve tudo o que foi pago")
    void saldoERetirada() throws Exception {
        modo("POR_NIVEL");
        VantagemConfig vantagem = vantagem("Cara", "60");
        VantagemConfig outra = vantagem("Outra", "100");
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long ficha = fichaDoJogador();
        Long linha = comprar(jogador, ficha, vantagem);

        como(jogador, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, linha))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.message").value(containsString("Faltam 20 pontos de vantagem.")));
        como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(jsonPath(motivos(vantagem)).value(contains(contains("Faltam 20 pontos"))));

        como(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", ficha, linha)).andExpect(status().is2xxSuccessful());

        // Com o saldo inteiro de volta, a de 100 cabe
        comprar(jogador, ficha, outra);
    }

    @Test
    @DisplayName("Criação em rascunho pelo jogador e NPC cobram por nível")
    void rascunhoENpc() throws Exception {
        modo("POR_NIVEL");
        VantagemConfig vantagem = vantagem("Fixa", "70");
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long rascunho = fichaDoJogador();
        comprar(jogador, rascunho, vantagem);

        Long npc = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Orc\",\"semLimiteDePontos\":true}".formatted(jogo.getId()), jogo.getId());
        Long linha = comprar(npc, vantagem);
        // NPC sem limite não confere saldo, mas registra o gasto de cada nível
        subir(npc, linha).andExpect(jsonPath("$.custoPago").value(140));
    }

    @Test
    @DisplayName("Desvantagem devolve os mesmos pontos e não custa nada nos dois modos")
    void desvantagemIgualNosDoisModos() throws Exception {
        modo("POR_NIVEL");
        VantagemConfig desvantagem = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome("Manco").formulaCusto("5").nivelMaximo(3).pontosDevolvidos(2)
                .tipoVantagem(TipoVantagem.DESVANTAGEM).ordemExibicao(91).build());
        Long ficha = ficha();

        Long linha = comprar(ficha, desvantagem);

        subir(ficha, linha)
                .andExpect(jsonPath("$.custoPago").value(0))
                .andExpect(jsonPath("$.pontosDevolvidos").value(4));
    }

    @Test
    @DisplayName("Regras: padrão POR_NIVEL, só muda o que veio, e o pacote leva o modo")
    void regrasEPacote() throws Exception {
        pacote().andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));
        como(mestre, get(REGRAS, jogo.getId())).andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));

        modo("TOTAL");
        modo("POR_NIVEL");
        como(mestre, put(REGRAS, jogo.getId()).content("{\"danoMembroAfetaVidaTotal\":false}"))
                .andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));

        pacote().andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));
        como(mestre, put(REGRAS, jogo.getId()).content("{\"modoCustoVantagem\":\"METADE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Duplicar e exportar levam o modo; arquivo antigo não mexe no modo do jogo")
    void duplicarEImportar() throws Exception {
        modo("POR_NIVEL");

        var copia = como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia %d\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        como(mestre, get(REGRAS, ((Number) ler(copia, "$.jogoId")).longValue()))
                .andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));

        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andExpect(jsonPath("$.regras.modoCustoVantagem").value("POR_NIVEL"))
                .andReturn().getResponse().getContentAsString();

        Long destino = criarJogo(mestre, "Destino " + jogo.getId()).getId();
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino).content(arquivo))
                .andExpect(status().isNoContent());
        como(mestre, get(REGRAS, destino)).andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));

        DocumentContext antigo = JsonPath.parse(arquivo);
        antigo.delete("$.regras.modoCustoVantagem");
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino).content(antigo.jsonString()))
                .andExpect(status().isNoContent());
        como(mestre, get(REGRAS, destino)).andExpect(jsonPath("$.modoCustoVantagem").value("POR_NIVEL"));
    }

    private ResultActions pacote() throws Exception {
        pacotesProntos.limpar();
        return como(mestre, get("/api/v1/jogos/{j}/pacote-regras", jogo.getId())).andExpect(status().isOk());
    }

    private void modo(String modo) throws Exception {
        como(mestre, put(REGRAS, jogo.getId()).content("{\"modoCustoVantagem\":\"%s\"}".formatted(modo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modoCustoVantagem").value(modo));
    }

    private VantagemConfig vantagem(String nome, String formula) {
        return vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).formulaCusto(formula).nivelMaximo(5)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
    }

    private Long ficha() throws Exception {
        return fichaDe(mestre);
    }

    private Long fichaDoJogador() throws Exception {
        return fichaDe(jogador);
    }

    private Long fichaDe(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario) throws Exception {
        var resposta = como(usuario, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long comprar(Long ficha, VantagemConfig vantagem) throws Exception {
        return comprar(mestre, ficha, vantagem);
    }

    private Long comprar(br.com.hydroom.rpg.fichacontrolador.model.Usuario usuario, Long ficha,
                         VantagemConfig vantagem) throws Exception {
        var resposta = como(usuario, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(vantagem.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private ResultActions subir(Long ficha, Long linha) throws Exception {
        return como(mestre, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, linha)).andExpect(status().isOk());
    }

    private ResultActions listar(Long ficha) throws Exception {
        return como(mestre, get("/api/v1/fichas/{f}/vantagens", ficha)).andExpect(status().isOk());
    }

    private void disponivel(Long ficha, VantagemConfig vantagem, org.hamcrest.Matcher<?> custo) throws Exception {
        como(mestre, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha)).andExpect(jsonPath(
                "$[?(@.vantagemConfigId == %d)].custoProximoNivel".formatted(vantagem.getId())).value(custo));
    }

    private String motivos(VantagemConfig vantagem) {
        return "$[?(@.vantagemConfigId == %d)].motivos".formatted(vantagem.getId());
    }
}
