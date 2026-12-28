package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.DadoDoConflito;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Mesa online: jogadas")
class MesaJogadaIntegrationTest extends ContratoMvcTestBase {

    private static final String MESA = "/api/v1/jogos/{j}/mesa";

    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private DadoDoConflito dado;

    private Long ficha;
    private Long aptidao;
    private Long bonus;

    @BeforeEach
    void montarMesa() throws Exception {
        when(dado.applyAsInt(anyInt())).thenAnswer(chamada -> chamada.getArgument(0));
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Aria\",\"jogadorId\":%d}".formatted(jogo.getId(), jogador.getId()),
                jogo.getId());
        sincronizar();
        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);
        aptidao = jdbc.queryForObject("select min(aptidao_config_id) from ficha_aptidoes where ficha_id=?",
                Long.class, ficha);
        bonus = jdbc.queryForObject("select min(bonus_config_id) from ficha_bonus where ficha_id=?",
                Long.class, ficha);
        jdbc.update("update ficha_aptidoes set total=6 where ficha_id=?", ficha);
        jdbc.update("update ficha_bonus set total=4 where ficha_id=?", ficha);
        regras("{\"partes\":{\"MESA_ONLINE\":true}}");
        como(mestre, post(MESA + "/abrir", jogo.getId())).andExpect(status().isOk());
        como(mestre, put(MESA + "/rolagem-livre", jogo.getId()).content("{\"livre\":true}")).andExpect(status().isOk());
    }

    private void regras(String corpo) throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content(corpo)).andExpect(status().isOk());
    }

    private static String chave() {
        return UUID.randomUUID().toString();
    }

    private String teste(String chave, String tipo, Long config, String mais) {
        return "{\"chave\":\"%s\",\"fichaId\":%d,\"tipo\":\"%s\",\"configId\":%d%s}"
                .formatted(chave, ficha, tipo, config, mais);
    }

    private static String livre(String grupos, int soma, String mais) {
        return "{\"chave\":\"%s\",\"tipo\":\"LIVRE\",\"livre\":{\"grupos\":[%s],\"soma\":%d}%s}"
                .formatted(chave(), grupos, soma, mais);
    }

    private ResultActions jogar(String corpo) throws Exception {
        return como(jogador, post(MESA + "/jogadas", jogo.getId()).content(corpo));
    }

    private String corpoDe(ResultActions resultado) throws Exception {
        return resultado.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private void recusa(ResultActions resultado, int status, String mensagem) throws Exception {
        resultado.andExpect(status().is(status)).andExpect(jsonPath("$.message").value(mensagem));
    }

    private int quantas() {
        sincronizar();
        return jdbc.queryForObject("select count(*) from mesa_jogadas where jogo_id=?", Integer.class, jogo.getId());
    }

    @Test
    @DisplayName("o servidor sorteia, soma o bônus da ficha e ignora bônus e total mandados no corpo")
    void bonusDoServidor() throws Exception {
        jogar(teste(chave(), "APTIDAO", aptidao, ",\"ajuste\":-2,\"bonus\":999,\"total\":999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quem").value("Aria"))
                .andExpect(jsonPath("$.dados[0].faces").value(20))
                .andExpect(jsonPath("$.dados[0].valor").value(20))
                .andExpect(jsonPath("$.bonus").value(6))
                .andExpect(jsonPath("$.ajuste").value(-2))
                .andExpect(jsonPath("$.total").value(24))
                .andExpect(jsonPath("$.fisico").value(false))
                .andExpect(jsonPath("$.minha").value(true))
                .andExpect(jsonPath("$.visibilidade").doesNotExist())
                .andExpect(jsonPath("$.fichaId").doesNotExist());
        jogar(teste(chave(), "BONUS", bonus, ""))
                .andExpect(jsonPath("$.total").value(24))
                .andExpect(jsonPath("$.tipo").value("BONUS"));
    }

    @Test
    @DisplayName("mesma chave devolve o mesmo resultado, com um sorteio, mesmo depois de encerrada")
    void mesmaChave() throws Exception {
        String pedido = teste(chave(), "APTIDAO", aptidao, "");
        String primeira = corpoDe(jogar(pedido));
        assertThat(corpoDe(jogar(pedido))).isEqualTo(primeira);
        verify(dado, times(1)).applyAsInt(anyInt());
        assertThat(quantas()).isEqualTo(1);

        como(mestre, post(MESA + "/encerrar", jogo.getId())).andExpect(status().isOk());

        assertThat(corpoDe(jogar(pedido))).isEqualTo(primeira);
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, "")), 409, "A mesa online está encerrada.");
    }

    @Test
    @DisplayName("mudar o bônus depois não muda a jogada; vida e essência ficam como estavam")
    void jogadaNaoMuda() throws Exception {
        String vida = "select concat(v.vida_total, '/', v.vida_atual, ' ', e.total, '/', e.essencia_atual) "
                + "from ficha_vida v, ficha_essencia e where v.ficha_id=? and e.ficha_id=v.ficha_id";
        String antes = jdbc.queryForObject(vida, String.class, ficha);
        String id = JsonPath.read(corpoDe(jogar(teste(chave(), "APTIDAO", aptidao, ""))), "$.id");

        jdbc.update("update ficha_aptidoes set total=50 where ficha_id=?", ficha);

        como(jogador, get(MESA + "/jogadas", jogo.getId()))
                .andExpect(jsonPath("$.jogadas[0].id").value(id))
                .andExpect(jsonPath("$.jogadas[0].total").value(26));
        assertThat(jdbc.queryForObject(vida, String.class, ficha)).isEqualTo(antes);
    }

    @Test
    @DisplayName("dado físico: um por dado e dentro das faces; a mais ou fora é recusado")
    void dadoFisico() throws Exception {
        jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[7]"))
                .andExpect(jsonPath("$.fisico").value(true))
                .andExpect(jsonPath("$.total").value(13));
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[7,3]")), 422, "Digite o número de cada dado.");
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[21]")), 422, "O d20 vai de 1 a 20.");
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[0]")), 422, "O d20 vai de 1 a 20.");
        verify(dado, never()).applyAsInt(anyInt());
    }

    @Test
    @DisplayName("sem rolar dados no aplicativo, só o físico é aceito")
    void soFisico() throws Exception {
        regras("{\"partes\":{\"ROLAR_DADOS\":false}}");

        recusa(jogar(teste(chave(), "APTIDAO", aptidao, "")), 422, "Neste jogo, digite o número do dado físico.");
        jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[9]")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("na ascensão vão dois dados, o segundo com o nome da etapa")
    void ascensao() throws Exception {
        String escada = corpoDe(como(mestre, get("/api/v1/jogos/{j}/regras/escada", jogo.getId())));
        String nome = JsonPath.read(escada, "$.ascensao[0].dado.nome");
        int faces = JsonPath.read(escada, "$.ascensao[0].dado.faces");
        jdbc.update("update fichas set ascensoes=1 where id=?", ficha);

        jogar(teste(chave(), "APTIDAO", aptidao, ""))
                .andExpect(jsonPath("$.dados.length()").value(2))
                .andExpect(jsonPath("$.dados[0].nome").doesNotExist())
                .andExpect(jsonPath("$.dados[1].faces").value(faces))
                .andExpect(jsonPath("$.dados[1].nome").value(nome))
                .andExpect(jsonPath("$.total").value(20 + faces + 6));
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[7]")), 422, "Digite o número de cada dado.");
    }

    @Test
    @DisplayName("número da sorte vale só no primeiro dado de um teste")
    void numeroDaSorte() throws Exception {
        String escada = corpoDe(como(mestre, get("/api/v1/jogos/{j}/regras/escada", jogo.getId())));
        int faces = JsonPath.read(escada, "$.ascensao[0].dado.faces");
        jdbc.update("update fichas set ascensoes=1, numero_sorte=2 where id=?", ficha);

        jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[2,1]")).andExpect(jsonPath("$.sorte").value(true));
        jogar(teste(chave(), "APTIDAO", aptidao, ",\"fisicos\":[1,2]")).andExpect(jsonPath("$.sorte").value(false));
        jogar(livre("{\"faces\":20,\"quantos\":1}", 0, ",\"fichaId\":" + ficha + ",\"fisicos\":[2]"))
                .andExpect(jsonPath("$.sorte").value(false));
        assertThat(faces).isGreaterThan(1);
    }

    @Test
    @DisplayName("dados livres: ordem dos grupos, soma, d100 inteiro e título padrão")
    void dadosLivres() throws Exception {
        String mais = ",\"fichaId\":" + ficha;
        jogar(livre("{\"faces\":6,\"quantos\":2},{\"faces\":100,\"quantos\":1}", 3, mais))
                .andExpect(jsonPath("$.titulo").value("Livre"))
                .andExpect(jsonPath("$.dados[*].faces").value(org.hamcrest.Matchers.contains(6, 6, 100)))
                .andExpect(jsonPath("$.dados[2].valor").value(100))
                .andExpect(jsonPath("$.bonus").value(3))
                .andExpect(jsonPath("$.total").value(115));
        jogar(livre("{\"faces\":100,\"quantos\":1}", 0, mais + ",\"titulo\":\"dano\",\"fisicos\":[100]"))
                .andExpect(jsonPath("$.titulo").value("dano"))
                .andExpect(jsonPath("$.total").value(100));

        String limite = "Escolha de 1 a 30 dados, de 2 a 1000 lados.";
        recusa(jogar(livre("{\"faces\":6,\"quantos\":31}", 0, mais)), 422, limite);
        recusa(jogar(livre("{\"faces\":6,\"quantos\":30},{\"faces\":6,\"quantos\":1}", 0, mais)), 422, limite);
        recusa(jogar(livre("{\"faces\":1,\"quantos\":1}", 0, mais)), 422, limite);
        recusa(jogar(livre("{\"faces\":1001,\"quantos\":1}", 0, mais)), 422, limite);
        recusa(jogar(livre("{\"faces\":6,\"quantos\":0}", 0, mais)), 422, limite);
        recusa(jogar(livre("", 0, mais)), 422, limite);
        recusa(jogar(livre("{\"faces\":6,\"quantos\":1}", 1000, mais)), 422, limite);
        jogar(livre("{\"faces\":6,\"quantos\":30}", -999, mais)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("jogador: só a própria ficha, em jogo, com o teste, à vista e com rolagem livre")
    void recusasDoJogador() throws Exception {
        String npc = "{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId());
        Long vilao = criarEObterId("/api/v1/jogos/{j}/npcs", npc, jogo.getId());
        var outroJogo = criarJogo(mestre, "Outro " + UUID.randomUUID());
        Long alheia = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"De lá\"}".formatted(outroJogo.getId()), outroJogo.getId());
        for (Long outra : List.of(vilao, alheia, 999_999L)) {
            recusa(jogar(livre("{\"faces\":6,\"quantos\":1}", 0, ",\"fichaId\":" + outra)), 404,
                    "Personagem não encontrado.");
        }
        recusa(jogar(livre("{\"faces\":6,\"quantos\":1}", 0, "")), 404, "Personagem não encontrado.");
        // O Mestre rola com qualquer ficha do jogo, mas não com a de outro
        recusa(como(mestre, post(MESA + "/jogadas", jogo.getId())
                        .content(livre("{\"faces\":6,\"quantos\":1}", 0, ",\"fichaId\":" + alheia))),
                404, "Personagem não encontrado.");
        como(mestre, post(MESA + "/jogadas", jogo.getId()).content(livre("{\"faces\":6,\"quantos\":1}", 0, "")))
                .andExpect(jsonPath("$.quem").value("Mestre"));

        for (String visibilidade : List.of("ESCONDIDA", "SO_TOTAL")) {
            recusa(jogar(teste(chave(), "APTIDAO", aptidao, ",\"visibilidade\":\"" + visibilidade + "\"")),
                    422, "Só o Mestre rola escondido.");
        }
        recusa(jogar(teste(chave(), "APTIDAO", 999_999L, "")), 422, "Este personagem não tem esse teste.");
        recusa(jogar(teste(chave(), "BONUS", 999_999L, "")), 422, "Este personagem não tem esse teste.");

        jdbc.update("update fichas set status='MORTA' where id=?", ficha);
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, "")), 422, "Este personagem não está em jogo.");
        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);

        como(mestre, put(MESA + "/rolagem-livre", jogo.getId()).content("{\"livre\":false}")).andExpect(status().isOk());
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, "")), 422, "Espere o Mestre chamar.");
    }

    @Test
    @DisplayName("teste com o dado dos testes ou as aptidões desligados é recusado")
    void partesDesligadas() throws Exception {
        regras("{\"partes\":{\"APTIDOES\":false}}");
        recusa(jogar(teste(chave(), "APTIDAO", aptidao, "")), 422, "As aptidões estão desligadas neste jogo.");
        regras("{\"partes\":{\"DADO_TESTE\":false}}");
        recusa(jogar(teste(chave(), "BONUS", bonus, "")), 422, "O dado nos testes está desligado neste jogo.");
    }

    @Test
    @DisplayName("campos fora do formato dão 400")
    void formato() throws Exception {
        for (String mais : List.of(",\"ajuste\":100", ",\"ajuste\":-100",
                ",\"titulo\":\"" + "x".repeat(41) + "\"")) {
            jogar(teste(chave(), "APTIDAO", aptidao, mais)).andExpect(status().isBadRequest());
        }
        for (String chaveRuim : List.of("curta", "x".repeat(41), "com espaço aqui")) {
            jogar(teste(chaveRuim, "APTIDAO", aptidao, "")).andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("quem rola sem ter entrado passa a estar na mesa, a não ser na escondida")
    void entraAoRolar() throws Exception {
        como(mestre, post(MESA + "/sair", jogo.getId())).andExpect(status().isNoContent());
        como(mestre, post(MESA + "/jogadas", jogo.getId()).content(livre("{\"faces\":6,\"quantos\":1}", 0, "")))
                .andExpect(status().isOk());
        como(jogador, get(MESA, jogo.getId())).andExpect(jsonPath("$.pessoas.length()").value(0));

        jogar(teste(chave(), "APTIDAO", aptidao, "")).andExpect(status().isOk());

        como(jogador, get(MESA, jogo.getId()))
                .andExpect(jsonPath("$.entrei").value(true))
                .andExpect(jsonPath("$.pessoas[0].nome").value("Aria"))
                .andExpect(jsonPath("$.jogadas.length()").value(1));
    }

    @Test
    @DisplayName("anular guarda o motivo e anular de novo não muda; anteriores só traz o que acabou")
    void anularEAnteriores() throws Exception {
        String id = JsonPath.read(corpoDe(jogar(teste(chave(), "APTIDAO", aptidao, ""))), "$.id");
        String anular = MESA + "/jogadas/{id}/anular";
        como(mestre, post(anular, jogo.getId(), id).content("{\"motivo\":\" \"}")).andExpect(status().isBadRequest());
        como(mestre, post(anular, jogo.getId(), id).content("{\"motivo\":\"Dado errado\"}"))
                .andExpect(jsonPath("$.anulada").value(true));
        como(mestre, post(anular, jogo.getId(), id).content("{\"motivo\":\"Outro\"}"))
                .andExpect(jsonPath("$.motivo").value("Dado errado"));
        como(jogador, get(MESA + "/anteriores", jogo.getId())).andExpect(jsonPath("$.length()").value(0));

        String codigo = JsonPath.read(corpoDe(como(jogador, get(MESA, jogo.getId()))), "$.codigo");
        como(mestre, post(MESA + "/encerrar", jogo.getId())).andExpect(status().isOk());

        como(jogador, get(MESA + "/anteriores", jogo.getId()))
                .andExpect(jsonPath("$[0].codigo").value(codigo))
                .andExpect(jsonPath("$[0].encerradaEm").exists());
        como(jogador, get(MESA + "/jogadas?mesa=" + codigo, jogo.getId()))
                .andExpect(jsonPath("$.jogadas[0].motivo").value("Dado errado"));
        como(jogador, get(MESA + "/jogadas?mesa=" + UUID.randomUUID(), jogo.getId()))
                .andExpect(jsonPath("$.jogadas.length()").value(0));
    }

    @Test
    @DisplayName("mesa vencida aparece nas anteriores com o fim 12 horas depois da última visível")
    void vencidaNasAnteriores() throws Exception {
        sincronizar();
        jdbc.update("update mesas_online set ultima_visivel_em=timestamp '2026-01-01 08:00:00' where jogo_id=?",
                jogo.getId());

        List<Map<String, String>> mesas = JsonPath.read(
                corpoDe(como(jogador, get(MESA + "/anteriores", jogo.getId()))), "$");

        assertThat(mesas).singleElement()
                .satisfies(m -> assertThat(m.get("encerradaEm")).startsWith("2026-01-01T20:00"));
    }
}
