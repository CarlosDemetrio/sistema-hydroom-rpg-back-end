package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.GeneroConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.IndoleConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.PresencaConfigRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Dinheiro do personagem: moedas, carteira, troca, extrato e dinheiro inicial")
class DinheiroContratoIntegrationTest extends ContratoMvcTestBase {

    private static final String MOEDAS = "/api/v1/configuracoes/moedas";
    private static final String CARTEIRA = "/api/v1/fichas/{f}/carteira";
    private static final String MOVIMENTOS = CARTEIRA + "/movimentos";
    private static final String TROCAS = CARTEIRA + "/trocas";
    private static final String EXTRATO = CARTEIRA + "/extrato";
    private static final String DA_CLASSE = "/api/v1/configuracoes/classes/{c}/dinheiro-inicial";
    private static final String DA_RACA = "/api/v1/configuracoes/racas/{r}/dinheiro-inicial";

    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private GeneroConfigRepository generoRepository;
    @Autowired private IndoleConfigRepository indoleRepository;
    @Autowired private PresencaConfigRepository presencaRepository;

    private Long bronze, prata, ouro, joia;
    private Long mercador, nobre;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        bronze = moeda("Bronze");
        prata = moeda("Prata");
        ouro = moeda("Ouro");
        joia = moeda("Joia");
        mercador = classe("Mercador");
        nobre = classe("Nobre");
    }

    // ==================== moedas ====================

    @Test
    @DisplayName("Jogo novo nasce com as 4 moedas; mudar a Prata recalcula as de cima sem tocar as carteiras")
    void moedasPadraoERecalculo() throws Exception {
        como(mestre, get(MOEDAS).param("jogoId", jogo.getId().toString())).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome").value(org.hamcrest.Matchers.contains("Bronze", "Prata", "Ouro", "Joia")))
                .andExpect(jsonPath("$[*].valorBase").value(org.hamcrest.Matchers.contains(1, 100, 10000, 10000000)))
                .andExpect(jsonPath("$[*].cor").value(org.hamcrest.Matchers.contains("#b08d57", "#c0c0c0", "#d4af37", "#7b61c9")))
                .andExpect(jsonPath("$[0].precoCatalogo").value(true))
                .andExpect(jsonPath("$[1].precoCatalogo").value(false));
        Long ficha = ficha(mercador, false);
        ganhar(ficha, ouro, 3);

        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"relacao\":50}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.valorBase").value(50));

        assertThat(valoresBase()).containsExactly(1, 50, 5000, 5000000);
        assertThat(saldos(ficha)).containsEntry("Ouro", 3);
        como(jogador, put(MOEDAS + "/{id}", prata).content("{\"relacao\":2}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Moeda sem valor fixo é pulada; uma só marcada para o preço; valor grande demais é recusado")
    void regrasDaMoeda() throws Exception {
        Long ficha = ficha(mercador, false);
        Long favor = criarEObterId(MOEDAS,
                "{\"jogoId\":%d,\"nome\":\"Favor\",\"cor\":\"#112233\",\"precoCatalogo\":true}".formatted(jogo.getId()));
        como(mestre, get(MOEDAS + "/{id}", favor)).andExpect(jsonPath("$.valorBase").doesNotExist())
                .andExpect(jsonPath("$.relacao").doesNotExist())
                .andExpect(jsonPath("$.precoCatalogo").value(true))
                .andExpect(jsonPath("$.ordemExibicao").value(5));
        como(mestre, get(MOEDAS + "/{id}", ouro)).andExpect(jsonPath("$.precoCatalogo").value(false));

        como(mestre, post(MOEDAS).content(
                "{\"jogoId\":%d,\"nome\":\"prata\",\"cor\":\"#112233\"}".formatted(jogo.getId())))
                .andExpect(status().isConflict());

        como(mestre, put(MOEDAS + "/reordenar").param("jogoId", jogo.getId().toString()).content(
                "{\"itens\":[{\"id\":%d,\"ordemExibicao\":1},{\"id\":%d,\"ordemExibicao\":2}]}".formatted(prata, bronze)))
                .andExpect(status().is2xxSuccessful());
        // Prata vira a primeira (vale 1); o Bronze fica com a relação 1 que tinha
        assertThat(valoresBase()).containsExactly(1, 1, 100, 100000, null);
        assertThat(saldos(ficha)).containsEntry("Favor", 0);
        // Por último: no teste a transação recusada não é desfeita
        como(mestre, put(MOEDAS + "/{id}", joia).content("{\"relacao\":1000000000000}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Valor grande demais"));
    }

    @Test
    @DisplayName("Jogo sem moedas não mostra dinheiro; o padrão volta por pedido e só uma vez")
    void jogoSemMoeda() throws Exception {
        Long ficha = ficha(mercador, false);
        como(mestre, post(MOEDAS + "/padrao").param("jogoId", jogo.getId().toString()))
                .andExpect(status().isConflict());
        for (Long id : List.of(ouro, joia, prata, bronze)) {
            como(mestre, delete(MOEDAS + "/{id}", id)).andExpect(status().isNoContent());
        }
        como(jogador, get(CARTEIRA, ficha)).andExpect(status().isOk())
                .andExpect(jsonPath("$.moedas.length()").value(0));
        como(jogador, post(MOEDAS + "/padrao").param("jogoId", jogo.getId().toString()))
                .andExpect(status().isForbidden());
        como(mestre, post(MOEDAS + "/padrao").param("jogoId", jogo.getId().toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[*].valorBase").value(org.hamcrest.Matchers.contains(1, 100, 10000, 10000000)));
    }

    @Test
    @DisplayName("Mudar a ordem e desfazer devolve o valor de cada moeda")
    void ordemDesfeitaDevolveOValor() throws Exception {
        reordenar(prata, bronze);
        assertThat(valoresBase()).containsExactly(1, 1, 100, 100000);
        reordenar(bronze, prata);
        assertThat(valoresBase()).containsExactly(1, 100, 10000, 10000000);
    }

    // ==================== importar moedas ====================

    /** As listas que todo arquivo traz, vazias. */
    private static final String LISTAS = "{\"atributos\":[],\"tiposAptidao\":[],\"aptidoes\":[],\"bonus\":[],"
            + "\"classes\":[],\"dadosProspeccao\":[],\"generos\":[],\"indoles\":[],\"membrosCorpo\":[],"
            + "\"niveis\":[],\"presencas\":[],\"racas\":[],\"vantagens\":[],";

    private static final String ARQUIVO = LISTAS + "\"moedas\":["
            + "{\"nome\":\"Cobre\",\"cor\":\"#aa5500\",\"ordemExibicao\":1,\"relacao\":1,\"precoCatalogo\":true},"
            + "{\"nome\":\"Prata\",\"cor\":\"#eeeeee\",\"ordemExibicao\":2,\"relacao\":7},"
            + "{\"nome\":\"Tostão\",\"cor\":\"#553300\",\"ordemExibicao\":3,\"relacao\":10}]}";

    @Test
    @DisplayName("Importar em jogo com as quatro padrão intactas troca a lista pela do arquivo")
    void importarSubstituiAsPadrao() throws Exception {
        precoNaPrata();

        importar(ARQUIVO);

        assertThat(nomesMoedas()).containsExactly("Cobre", "Prata", "Tostão");
        assertThat(valoresBase()).containsExactly(1, 7, 70);
    }

    @Test
    @DisplayName("Moeda dos preços sem valor: importa sem 500; sem como converter, o item entra sem preço")
    void importarComMoedaSemValor() throws Exception {
        como(mestre, put(MOEDAS + "/{id}", bronze).content("{\"precoCatalogo\":true,\"relacao\":null}")).andExpect(status().isOk());
        var origem = criarJogo(mestre, "Origem " + UUID.randomUUID());
        String deOutroJogo = como(mestre, get("/api/v1/jogos/{j}/config/export", origem.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        apagarItem("Adaga");

        como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId())
                .content(ARQUIVO.replace("\"moedas\":[", "\"itens\":[{\"nome\":\"Relíquia\",\"raridadeNome\":"
                        + "\"Comum\",\"tipoNome\":\"Adaga\",\"peso\":1,\"valor\":7}],\"moedas\":[")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avisos[0]").value(org.hamcrest.Matchers
                        .containsString("sem preço")));
        sincronizar();
        assertThat(precoDe("Relíquia")).isNull();

        // O mesmo nome de moeda dos dois lados: o número quer dizer o mesmo
        como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId()).content(deOutroJogo))
                .andExpect(status().is2xxSuccessful());
        sincronizar();
        assertThat(precoDe("Adaga")).isEqualTo(6_000);
    }

    @ParameterizedTest(name = "preço em {0}")
    @ValueSource(strings = {"Ouro", "Prata"})
    @DisplayName("Bronze apagado volta embaixo da escada: todas valem o mesmo de antes e a carteira não muda")
    void moedaApagadaVoltaNoLugar(String marcada) throws Exception {
        String deOutroJogo = exportarJogoNovo();
        como(mestre, put(MOEDAS + "/{id}", marcada.equals("Ouro") ? ouro : prata)
                .content("{\"precoCatalogo\":true}")).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        ganhar(ficha, ouro, 3);
        ganhar(ficha, prata, 7);
        como(mestre, delete(MOEDAS + "/{id}", bronze)).andExpect(status().isNoContent());
        assertThat(valoresBase()).containsExactly(1, 100, 100000);

        importar(deOutroJogo);
        sincronizar();

        assertThat(nomesMoedas()).containsExactly("Bronze", "Prata", "Ouro", "Joia");
        assertThat(valoresBase()).containsExactly(1, 100, 10000, 10000000);
        assertThat(saldos(ficha)).containsEntry("Bronze", 0).containsEntry("Prata", 7).containsEntry("Ouro", 3);
    }

    @ParameterizedTest(name = "Ouro = {0} Bronze depois de apagar a Prata")
    @CsvSource(delimiter = ';', value = {"10000; Bronze,Prata,Ouro,Joia; 1,100,10000,10000000",
            "100; Bronze,Ouro,Joia,Prata; 1,100,100000,"})
    @DisplayName("Moeda do meio volta entre as vizinhas só se as que ficaram valem o que o arquivo diz")
    void moedaDoMeio(int ouroEmBronze, String nomes, String valores) throws Exception {
        String deOutroJogo = exportarJogoNovo();
        como(mestre, delete(MOEDAS + "/{id}", prata)).andExpect(status().isNoContent());
        como(mestre, put(MOEDAS + "/{id}", ouro).content("{\"relacao\":%d}".formatted(ouroEmBronze)))
                .andExpect(status().isOk());

        importar(deOutroJogo);
        sincronizar();

        assertThat(nomesMoedas()).containsExactly(nomes.split(","));
        assertThat(valoresBase()).containsExactlyElementsOf(Arrays.stream(valores.split(",", -1))
                .map(v -> v.isEmpty() ? null : Integer.valueOf(v)).toList());
    }

    @Test
    @DisplayName("Sem como saber o lugar, a moeda apagada volta sem valor, com aviso")
    void moedaApagadaSemLugar() throws Exception {
        String deOutroJogo = exportarJogoNovo();
        como(mestre, put(MOEDAS + "/{id}", ouro).content("{\"precoCatalogo\":true}")).andExpect(status().isOk());
        como(mestre, delete(MOEDAS + "/{id}", bronze)).andExpect(status().isNoContent());
        // Ouro = 30 Pratas aqui: pela Prata o Bronze vale 0,01, pelo Ouro vale 0,003
        como(mestre, put(MOEDAS + "/{id}", ouro).content("{\"relacao\":30}")).andExpect(status().isOk());

        como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId()).content(deOutroJogo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avisos", org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.containsString("voltaram sem valor"))));
        sincronizar();

        assertThat(nomesMoedas()).containsExactly("Prata", "Ouro", "Joia", "Bronze");
        assertThat(valoresBase()).containsExactly(1, 30, 30000, null);
    }

    @Test
    @DisplayName("PUT sem relacao não mexe nela; nulo explícito tira o valor fixo")
    void relacaoAusenteNaoApaga() throws Exception {
        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"cor\":\"#ffffff\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.relacao").value(100));
        assertThat(valoresBase()).containsExactly(1, 100, 10000, 10000000);

        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"relacao\":null}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.relacao").doesNotExist());
        assertThat(valoresBase()).containsExactly(1, null, 100, 100000);
    }

    private String exportarJogoNovo() throws Exception {
        var origem = criarJogo(mestre, "Origem " + UUID.randomUUID());
        return como(mestre, get("/api/v1/jogos/{j}/config/export", origem.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    @DisplayName("Padrão mudada: a de mesmo nome fica como está e as novas entram no fim, sem valor")
    void importarNaoMudaQuantoAsOutrasValem() throws Exception {
        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"relacao\":50}")).andExpect(status().isOk());

        importar(ARQUIVO);

        assertThat(nomesMoedas()).containsExactly("Bronze", "Prata", "Ouro", "Joia", "Cobre", "Tostão");
        assertThat(valoresBase()).containsExactly(1, 50, 5000, 5000000, null, null);
    }

    @Test
    @DisplayName("Padrão intacta mas com saldo em ficha também não é substituída")
    void importarNaoSubstituiMoedaEmUso() throws Exception {
        ganhar(ficha(mercador, false), bronze, 1);

        importar(ARQUIVO);

        assertThat(nomesMoedas()).containsExactly("Bronze", "Prata", "Ouro", "Joia", "Cobre", "Tostão");
        assertThat(valoresBase()).containsExactly(1, 100, 10000, 10000000, null, null);
    }

    @Test
    @DisplayName("Moeda inválida no arquivo dá 422 dizendo o campo")
    void importarMoedaInvalida() throws Exception {
        for (String[] caso : new String[][]{
                {"cor", "\"nome\":\"Cobre\",\"cor\":\"vermelho\""},
                {"nome", "\"nome\":\"" + "x".repeat(51) + "\",\"cor\":\"#aa5500\""},
                {"relacao", "\"nome\":\"Cobre\",\"cor\":\"#aa5500\",\"relacao\":0"}}) {
            como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId())
                    .content(LISTAS + "\"moedas\":[{" + caso[1] + "}]}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("moedas[0]." + caso[0])));
        }
    }

    // ==================== miúdos ====================

    @Test
    @DisplayName("Quantia com casa decimal é recusada em vez de cortada")
    void quantiaDecimal() throws Exception {
        Long ficha = ficha(mercador, false);
        como(jogador, post(MOVIMENTOS, ficha).content(
                "{\"id\":\"decimal-00001\",\"itens\":[{\"moedaId\":%d,\"valor\":1.5}]}".formatted(bronze)))
                .andExpect(status().isBadRequest());
        como(jogador, post(TROCAS, ficha).content(
                "{\"id\":\"decimal-00002\",\"deMoedaId\":%d,\"paraMoedaId\":%d,\"quantidade\":1.5}"
                        .formatted(bronze, prata)))
                .andExpect(status().isBadRequest());
        como(mestre, put(DA_CLASSE, mercador).content(
                "{\"itens\":[{\"moedaId\":%d,\"quantidade\":1.5}]}".formatted(bronze)))
                .andExpect(status().isBadRequest());
        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"relacao\":1.5}")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Página enorme do extrato vem vazia")
    void paginaEnorme() throws Exception {
        Long ficha = ficha(mercador, false);
        ganhar(ficha, bronze, 1);
        como(jogador, get(EXTRATO, ficha).param("page", "2147483647")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    private void reordenar(Long primeira, Long segunda) throws Exception {
        como(mestre, put(MOEDAS + "/reordenar").param("jogoId", jogo.getId().toString()).content(
                "{\"itens\":[{\"id\":%d,\"ordemExibicao\":1},{\"id\":%d,\"ordemExibicao\":2}]}"
                        .formatted(primeira, segunda)))
                .andExpect(status().is2xxSuccessful());
    }

    private void importar(String arquivo) throws Exception {
        como(mestre, post("/api/v1/jogos/{j}/config/import", jogo.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        sincronizar();
    }

    private List<String> nomesMoedas() throws Exception {
        return JsonPath.read(como(mestre, get(MOEDAS).param("jogoId", jogo.getId().toString()))
                .andReturn().getResponse().getContentAsString(), "$[*].nome");
    }

    // ==================== carteira ====================

    @Test
    @DisplayName("O mesmo movimento conta uma vez; em outra ficha é recusado")
    void movimentoRepetido() throws Exception {
        Long ficha = ficha(mercador, false);
        Long outra = ficha(mercador, false);
        String pedido = movimento("toque-duplo-1", "achou", bronze, 7);

        como(jogador, post(MOVIMENTOS, ficha).content(pedido)).andExpect(status().isOk())
                .andExpect(jsonPath("$.podeEditar").value(true))
                .andExpect(jsonPath("$.moedas[0].quantidade").value(7));
        como(jogador, post(MOVIMENTOS, ficha).content(pedido)).andExpect(status().isOk())
                .andExpect(jsonPath("$.moedas[0].quantidade").value(7));
        como(jogador, get(EXTRATO, ficha)).andExpect(jsonPath("$.totalElements").value(1));
        como(jogador, post(MOVIMENTOS, outra).content(pedido)).andExpect(status().isUnprocessableEntity());
        assertThat(saldos(outra)).containsEntry("Bronze", 0);
    }

    @Test
    @DisplayName("Gasto maior que o saldo num movimento de duas moedas não muda nada")
    void gastoMaiorQueOSaldo() throws Exception {
        Long ficha = ficha(mercador, false);
        ganhar(ficha, bronze, 10);
        ganhar(ficha, prata, 3);

        como(jogador, post(MOVIMENTOS, ficha).content(
                "{\"id\":\"compra-cara-1\",\"itens\":[{\"moedaId\":%d,\"valor\":-4},{\"moedaId\":%d,\"valor\":-5}]}"
                        .formatted(bronze, prata)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Você tem 3 de Prata e precisa de 5."));

        assertThat(saldos(ficha)).containsEntry("Bronze", 10).containsEntry("Prata", 3);
        como(jogador, get(EXTRATO, ficha)).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @DisplayName("Pedido fora da regra é recusado sem gravar")
    void pedidoForaDaRegra() throws Exception {
        Long ficha = ficha(mercador, false);
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("curto", null, bronze, 1)))
                .andExpect(status().isBadRequest());
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("zero-0000001", null, bronze, 0)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("grande-000001", null, bronze, 1000000000001L)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("teto-00000001", null, bronze, 1000000000000L)))
                .andExpect(status().isOk());
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("teto-00000002", null, bronze, 1)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, post(MOVIMENTOS, ficha).content("{\"id\":\"vazio-000001\",\"itens\":[]}"))
                .andExpect(status().isBadRequest());
        como(jogador, post(MOVIMENTOS, ficha).content(
                "{\"id\":\"repetida-00001\",\"itens\":[{\"moedaId\":%d,\"valor\":1},{\"moedaId\":%d,\"valor\":1}]}"
                        .formatted(prata, prata)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("inexistente-01", null, 999999L, 1)))
                .andExpect(status().isNotFound());
        como(jogador, get(EXTRATO, ficha)).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("Troca só em múltiplo exato; 215 Joias em Bronze não estouram")
    void trocas() throws Exception {
        Long ficha = ficha(mercador, false);
        ganhar(ficha, bronze, 300);
        ganhar(ficha, joia, 215);

        como(jogador, post(TROCAS, ficha).content(troca("troca-000001", bronze, prata, 250)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Informe um múltiplo de 100 Bronze"));
        como(jogador, post(TROCAS, ficha).content(troca("troca-000002", bronze, prata, 300)))
                .andExpect(status().isOk());
        como(jogador, post(TROCAS, ficha).content(troca("troca-000002", bronze, prata, 300)))
                .andExpect(status().isOk());
        assertThat(saldos(ficha)).containsEntry("Bronze", 0).containsEntry("Prata", 3);

        como(jogador, post(TROCAS, ficha).content(troca("troca-000003", joia, bronze, 215)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moedas[0].quantidade").value(2150000000L));
        como(jogador, post(TROCAS, ficha).content(troca("troca-000004", prata, prata, 1)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, post(TROCAS, ficha).content(troca("troca-000005", prata, bronze, 4)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Você tem 3 de Prata e precisa de 4."));
        Long favor = criarEObterId(MOEDAS,
                "{\"jogoId\":%d,\"nome\":\"Favor\",\"cor\":\"#112233\"}".formatted(jogo.getId()));
        como(jogador, post(TROCAS, ficha).content(troca("troca-000006", prata, favor, 1)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, get(EXTRATO, ficha).param("size", "1")).andExpect(jsonPath("$.content[0].tipo").value("TROCA"));
    }

    @Test
    @DisplayName("Extrato guarda quem, quando e por quê, do mais novo para o mais antigo")
    void extrato() throws Exception {
        Long ficha = ficha(mercador, false);
        como(mestre, post(MOVIMENTOS, ficha).content(movimento("premio-000001", "recompensa", prata, 8)))
                .andExpect(status().isOk());
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("gasto-0000001", "estalagem", prata, -3)))
                .andExpect(status().isOk());

        como(jogador, get(EXTRATO, ficha)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].movimentoId").value("gasto-0000001"))
                .andExpect(jsonPath("$.content[0].tipo").value("GASTO"))
                .andExpect(jsonPath("$.content[0].moedaNome").value("Prata"))
                .andExpect(jsonPath("$.content[0].delta").value(-3))
                .andExpect(jsonPath("$.content[0].saldoDepois").value(5))
                .andExpect(jsonPath("$.content[0].motivo").value("estalagem"))
                .andExpect(jsonPath("$.content[0].autor").value("Jogador Contrato"))
                .andExpect(jsonPath("$.content[0].criadoEm").exists())
                .andExpect(jsonPath("$.content[1].tipo").value("GANHO"))
                .andExpect(jsonPath("$.content[1].autor").value("Mestre Contrato"));
    }

    @Test
    @DisplayName("Jogador não mexe em ficha alheia nem em NPC; ficha morta não recebe")
    void acessoEFichaEncerrada() throws Exception {
        var colega = criarUsuario("Colega", "JOGADOR");
        participar(jogo, colega, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long ficha = ficha(mercador, false);
        Long npc = ficha(mercador, true);

        como(colega, get(CARTEIRA, ficha)).andExpect(status().isForbidden());
        como(colega, get(EXTRATO, ficha)).andExpect(status().isForbidden());
        como(colega, post(MOVIMENTOS, ficha).content(movimento("alheia-000001", null, bronze, 1)))
                .andExpect(status().isForbidden());
        como(colega, post(TROCAS, ficha).content(troca("alheia-000002", bronze, prata, 100)))
                .andExpect(status().isForbidden());
        como(jogador, get(CARTEIRA, npc)).andExpect(status().isNotFound());
        como(jogador, post(MOVIMENTOS, npc).content(movimento("npc-00000001", null, bronze, 1)))
                .andExpect(status().isNotFound());
        como(mestre, post(MOVIMENTOS, npc).content(movimento("npc-00000002", null, bronze, 1)))
                .andExpect(status().isOk());

        ganhar(ficha, bronze, 5);
        entityManager.createQuery("update Ficha f set f.status = 'MORTA' where f.id = :id")
                .setParameter("id", ficha).executeUpdate();
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("morta-0000001", null, bronze, 1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Esta ficha está morta e não recebe mudanças."));
        como(jogador, get(CARTEIRA, ficha)).andExpect(status().isOk())
                .andExpect(jsonPath("$.podeEditar").value(false))
                .andExpect(jsonPath("$.moedas[0].quantidade").value(5));
    }

    // ==================== dinheiro inicial ====================

    @Test
    @DisplayName("Dinheiro inicial é do Mestre, troca a lista toda e só aceita moeda do jogo e valor positivo")
    void dinheiroInicialDaConfiguracao() throws Exception {
        como(jogador, put(DA_CLASSE, mercador).content(itens(bronze, 5))).andExpect(status().isForbidden());
        como(mestre, put(DA_CLASSE, mercador).content(itens(bronze, 0))).andExpect(status().isBadRequest());
        como(mestre, put(DA_CLASSE, mercador).content(itens(999999L, 1))).andExpect(status().isNotFound());
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 2))).andExpect(status().isOk());
        como(mestre, put(DA_CLASSE, mercador).content(itens(bronze, 30))).andExpect(status().isOk());
        como(jogador, get(DA_CLASSE, mercador)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].moedaId").value(bronze))
                .andExpect(jsonPath("$[0].nome").value("Bronze"))
                .andExpect(jsonPath("$[0].quantidade").value(30));
    }

    @Test
    @DisplayName("Rascunho recebe o dinheiro, trocar de classe ajusta, concluir duas vezes não soma")
    void dinheiroNoKit() throws Exception {
        Long raca = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        como(mestre, put(DA_CLASSE, nobre).content(itens(ouro, 2))).andExpect(status().isOk());
        como(mestre, put(DA_RACA, raca).content(itens(prata, 1))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        assertThat(saldos(ficha)).containsEntry("Prata", 10);

        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"racaId\":%d}".formatted(raca)))
                .andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{}")).andExpect(status().isOk());
        assertThat(saldos(ficha)).containsEntry("Prata", 11);
        como(jogador, get("/api/v1/fichas/{f}/kit-inicial", ficha)).andExpect(status().isOk())
                .andExpect(jsonPath("$.temKit").value(true))
                .andExpect(jsonPath("$.dinheiro.length()").value(2))
                .andExpect(jsonPath("$.dinheiro[0].moedaId").value(prata))
                .andExpect(jsonPath("$.dinheiro[0].nome").value("Prata"))
                .andExpect(jsonPath("$.dinheiro[0].cor").value("#c0c0c0"))
                .andExpect(jsonPath("$.dinheiro[0].quantidade").value(10))
                .andExpect(jsonPath("$.dinheiro[0].origem").value("CLASSE"))
                .andExpect(jsonPath("$.dinheiro[0].origemNome").value("Mercador"))
                .andExpect(jsonPath("$.dinheiro[1].origem").value("RACA"));

        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(nobre)))
                .andExpect(status().isOk());
        assertThat(saldos(ficha)).containsEntry("Prata", 1).containsEntry("Ouro", 2);
        como(jogador, get(EXTRATO, ficha)).andExpect(jsonPath("$.content[0].tipo").value("INICIAL"))
                .andExpect(jsonPath("$.content[0].autor").value("Mestre Contrato"));

        concluir(ficha);
        concluir(ficha);
        assertThat(saldos(ficha)).containsEntry("Prata", 1).containsEntry("Ouro", 2);
        // Fora do rascunho, mudar a configuração não mexe na carteira
        como(mestre, put(DA_CLASSE, nobre).content(itens(ouro, 50))).andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{}")).andExpect(status().isOk());
        assertThat(saldos(ficha)).containsEntry("Ouro", 2);
    }

    @Test
    @DisplayName("Gasto no rascunho: a troca de classe tira só o que há; NPC com kit pulado zera")
    void kitSemSaldoNegativoEPulado() throws Exception {
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        como(jogador, post(MOVIMENTOS, ficha).content(movimento("gasto-rascunho", null, prata, -8)))
                .andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(nobre)))
                .andExpect(status().isOk());
        assertThat(saldos(ficha)).containsEntry("Prata", 0);

        Long npc = ficha(mercador, true);
        assertThat(saldos(npc)).containsEntry("Prata", 10);
        como(mestre, put("/api/v1/fichas/{f}/kit-inicial", npc).content("{\"pular\":true}")).andExpect(status().isOk());
        assertThat(saldos(npc)).containsEntry("Prata", 0);
        como(mestre, put("/api/v1/fichas/{f}/kit-inicial", npc).content("{\"pular\":false}")).andExpect(status().isOk());
        assertThat(saldos(npc)).containsEntry("Prata", 10);
    }

    @Test
    @DisplayName("O que já foi gasto não sai depois do que o Mestre deu")
    void gastoNaoSaiDoQueOMestreDeu() throws Exception {
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        ganhar(ficha, prata, -10);
        trocarClasse(ficha, nobre);
        ganhar(ficha, prata, 7);

        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"nome\":\"Outro nome\"}")).andExpect(status().isOk());

        assertThat(saldos(ficha)).containsEntry("Prata", 7);
    }

    @Test
    @DisplayName("Trocar de classe tira só o que sobrou do dinheiro inicial, e em círculo não cria nada")
    void tiraSoOQueSobrouDoInicial() throws Exception {
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        ganhar(ficha, prata, 7);
        ganhar(ficha, prata, -5);

        trocarClasse(ficha, nobre);
        assertThat(saldos(ficha)).containsEntry("Prata", 7);
        trocarClasse(ficha, mercador);
        assertThat(saldos(ficha)).containsEntry("Prata", 12);
        trocarClasse(ficha, nobre);
        assertThat(saldos(ficha)).containsEntry("Prata", 7);
    }

    @Test
    @DisplayName("O gasto que não voltou desconta de outro dinheiro inicial")
    void gastoDescontaDeOutroInicial() throws Exception {
        Long rico = classe("Rico");
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        como(mestre, put(DA_CLASSE, rico).content(itens(prata, 15))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        ganhar(ficha, prata, -10);

        trocarClasse(ficha, nobre);
        trocarClasse(ficha, rico);

        assertThat(saldos(ficha)).containsEntry("Prata", 5);
    }

    @Test
    @DisplayName("A cópia sabe quanto do dinheiro inicial já foi gasto")
    void copiaNaoTiraOQueOMestreDeu() throws Exception {
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        ganhar(ficha, prata, -10);
        ganhar(ficha, prata, 7);
        String corpo = como(mestre, post("/api/v1/fichas/{f}/duplicar", ficha)
                .content("{\"novoNome\":\"Cópia\",\"manterJogador\":true}"))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        Long copia = ((Number) JsonPath.read(corpo, "$.fichaId")).longValue();

        trocarClasse(copia, nobre);

        assertThat(saldos(copia)).containsEntry("Prata", 7);
    }

    private void trocarClasse(Long ficha, Long classe) throws Exception {
        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(classe)))
                .andExpect(status().isOk());
    }

    // ==================== exclusão e cópias ====================

    @Test
    @DisplayName("Moeda em uso não se apaga: saldo, dinheiro inicial e preço do catálogo")
    void exclusaoEmUso() throws Exception {
        Long ficha = ficha(mercador, false);
        ganhar(ficha, bronze, 1);
        como(mestre, put(DA_CLASSE, nobre).content(itens(ouro, 2))).andExpect(status().isOk());
        precoNaPrata();

        como(mestre, delete(MOEDAS + "/{id}", bronze)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("1 ficha")));
        como(mestre, delete(MOEDAS + "/{id}", ouro)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("1 classe (Nobre)")));
        como(mestre, delete(MOEDAS + "/{id}", prata)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("escolha outra para o preço do catálogo")));

        como(jogador, post(MOVIMENTOS, ficha).content(movimento("zerar-000001", null, bronze, -1)))
                .andExpect(status().isOk());
        como(mestre, delete(MOEDAS + "/{id}", bronze)).andExpect(status().isNoContent());
        como(jogador, get(EXTRATO, ficha)).andExpect(jsonPath("$.content[0].moedaNome").value("(excluída)"));
        como(jogador, get(CARTEIRA, ficha)).andExpect(jsonPath("$.moedas.length()").value(3));
        assertThat(valoresBase()).containsExactly(1, 100, 100000);
    }

    @Test
    @DisplayName("Duplicar a ficha copia saldos e dinheiro inicial, sem dar de novo")
    void duplicarFicha() throws Exception {
        como(mestre, put(DA_CLASSE, mercador).content(itens(prata, 10))).andExpect(status().isOk());
        Long ficha = ficha(mercador, false);
        ganhar(ficha, bronze, 4);

        String corpo = como(mestre, post("/api/v1/fichas/{f}/duplicar", ficha)
                .content("{\"novoNome\":\"Cópia\",\"manterJogador\":true}"))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        Long copia = ((Number) JsonPath.read(corpo, "$.fichaId")).longValue();
        como(mestre, put("/api/v1/fichas/{f}", copia).content("{}")).andExpect(status().isOk());

        assertThat(saldos(copia)).containsEntry("Prata", 10).containsEntry("Bronze", 4);
        como(jogador, get(EXTRATO, copia)).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipo").value("INICIAL"));
    }

    @Test
    @DisplayName("Exportar, importar e duplicar o jogo levam moedas e dinheiro inicial")
    void exportarImportarEDuplicarJogo() throws Exception {
        Long raca = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        String nomeDaRaca = racaRepository.findById(raca).orElseThrow().getNome();
        Long favor = criarEObterId(MOEDAS,
                "{\"jogoId\":%d,\"nome\":\"Favor\",\"cor\":\"#112233\"}".formatted(jogo.getId()));
        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"relacao\":50}")).andExpect(status().isOk());
        como(mestre, put(DA_CLASSE, mercador).content(itens(favor, 3))).andExpect(status().isOk());
        como(mestre, put(DA_RACA, raca).content(itens(prata, 4))).andExpect(status().isOk());

        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var destino = criarJogo(mestre, "Destino " + UUID.randomUUID());
        List<Number> doDestino = JsonPath.read(como(mestre, get(MOEDAS)
                .param("jogoId", destino.getId().toString())).andReturn().getResponse().getContentAsString(),
                "$[*].id");
        // A do preço do catálogo (Bronze) só sai quando for a última
        for (int i : new int[]{3, 2, 1, 0}) {
            como(mestre, delete(MOEDAS + "/{id}", doDestino.get(i))).andExpect(status().isNoContent());
        }
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        conferirCopia(destino.getId(), nomeDaRaca);

        String corpo = como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Duplicado %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        conferirCopia(((Number) JsonPath.read(corpo, "$.jogoId")).longValue(), nomeDaRaca);
    }

    // ==================== apoio ====================

    private void apagarItem(String nome) {
        entityManager.createNativeQuery("delete from kit_item where item_config_id in "
                + "(select id from item_configs where jogo_id = ?1 and nome = ?2)")
                .setParameter(1, jogo.getId()).setParameter(2, nome).executeUpdate();
        entityManager.createNativeQuery("update item_configs set deleted_at = current_timestamp, "
                + "nome = 'apagado' where jogo_id = ?1 and nome = ?2")
                .setParameter(1, jogo.getId()).setParameter(2, nome).executeUpdate();
        sincronizar();
    }

    private Object precoDe(String nome) {
        return entityManager.createNativeQuery("select valor from item_configs where jogo_id = ?1 and nome = ?2 "
                + "and deleted_at is null").setParameter(1, jogo.getId()).setParameter(2, nome).getSingleResult();
    }

    /** Como os jogos que já nasceram com o preço na Prata. */
    private void precoNaPrata() throws Exception {
        como(mestre, put(MOEDAS + "/{id}", prata).content("{\"precoCatalogo\":true,\"relacao\":100}")).andExpect(status().isOk());
        entityManager.createNativeQuery("update item_configs set valor = valor / 100 where jogo_id = ?1")
                .setParameter(1, jogo.getId()).executeUpdate();
        sincronizar();
    }

    /** As classes novas do destino importado e do duplicado levam o dinheiro; raça que já existe fica como está. */
    private void conferirCopia(Long jogoId, String nomeDaRaca) throws Exception {
        String moedas = como(mestre, get(MOEDAS).param("jogoId", jogoId.toString()))
                .andReturn().getResponse().getContentAsString();
        assertThat((List<String>) JsonPath.read(moedas, "$[*].nome"))
                .containsExactly("Bronze", "Prata", "Ouro", "Joia", "Favor");
        assertThat((List<Integer>) JsonPath.read(moedas, "$[*].valorBase"))
                .containsExactly(1, 50, 5000, 5000000, null);
        assertThat((List<Boolean>) JsonPath.read(moedas, "$[*].precoCatalogo"))
                .containsExactly(true, false, false, false, false);
        List<Number> classes = JsonPath.read(como(mestre, get("/api/v1/configuracoes/classes")
                        .param("jogoId", jogoId.toString())).andReturn().getResponse().getContentAsString(),
                "$[?(@.nome == 'Mercador')].id");
        como(mestre, get(DA_CLASSE, classes.getFirst().longValue()))
                .andExpect(jsonPath("$[0].nome").value("Favor"))
                .andExpect(jsonPath("$[0].quantidade").value(3));
    }

    private Long moeda(String nome) throws Exception {
        List<Number> ids = JsonPath.read(como(mestre, get(MOEDAS).param("jogoId", jogo.getId().toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
                "$[?(@.nome == '" + nome + "')].id");
        return ids.getFirst().longValue();
    }

    private List<Integer> valoresBase() throws Exception {
        return ler(como(mestre, get(MOEDAS).param("jogoId", jogo.getId().toString())), "$[*].valorBase");
    }

    private Long classe(String nome) throws Exception {
        return criarEObterId("/api/v1/configuracoes/classes",
                "{\"jogoId\":%d,\"nome\":\"%s\"}".formatted(jogo.getId(), nome));
    }

    private Long ficha(Long classe, boolean npc) throws Exception {
        return criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"P %s\",\"classeId\":%d,\"isNpc\":%s%s}".formatted(jogo.getId(),
                        UUID.randomUUID(), classe, npc, npc ? "" : ",\"jogadorId\":" + jogador.getId()),
                jogo.getId());
    }

    private void concluir(Long ficha) throws Exception {
        como(mestre, put("/api/v1/fichas/{f}", ficha).content(
                "{\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d}".formatted(
                        generoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                        indoleRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                        presencaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId())))
                .andExpect(status().isOk());
        preencherAparencia(ficha);
        como(mestre, put("/api/v1/fichas/{f}/completar", ficha)).andExpect(status().isOk());
    }

    private Map<String, Integer> saldos(Long ficha) throws Exception {
        String corpo = como(mestre, get(CARTEIRA, ficha)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> moedas = JsonPath.read(corpo, "$.moedas");
        Map<String, Integer> saldos = new LinkedHashMap<>();
        moedas.forEach(m -> saldos.put((String) m.get("nome"), ((Number) m.get("quantidade")).intValue()));
        return saldos;
    }

    private void ganhar(Long ficha, Long moeda, long valor) throws Exception {
        como(mestre, post(MOVIMENTOS, ficha).content(movimento(UUID.randomUUID().toString(), null, moeda, valor)))
                .andExpect(status().isOk());
    }

    private static String movimento(String id, String motivo, Long moeda, long valor) {
        return "{\"id\":\"%s\",\"motivo\":%s,\"itens\":[{\"moedaId\":%d,\"valor\":%d}]}"
                .formatted(id, motivo == null ? "null" : "\"" + motivo + "\"", moeda, valor);
    }

    private static String troca(String id, Long de, Long para, long quantidade) {
        return "{\"id\":\"%s\",\"deMoedaId\":%d,\"paraMoedaId\":%d,\"quantidade\":%d}".formatted(id, de, para, quantidade);
    }

    private static String itens(Long moeda, long quantidade) {
        return "{\"itens\":[{\"moedaId\":%d,\"quantidade\":%d}]}".formatted(moeda, quantidade);
    }
}
