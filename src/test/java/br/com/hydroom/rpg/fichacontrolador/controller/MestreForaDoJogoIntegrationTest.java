package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * BE-86: Mestre com a participação banida, pendente ou removida não lê nem grava o jogo. As rotas vêm do
 * Spring: rota nova do jogo sem a conferência quebra este teste. Configuração e ficha têm varredura própria.
 */
@DisplayName("Mestre fora do jogo não age como Mestre")
class MestreForaDoJogoIntegrationTest extends ContratoMvcTestBase {

    /** Respondem a qualquer conta, por serem a porta de entrada: não leem nem gravam nada do jogo. */
    private static final Set<String> DE_QUEM_ESTA_FORA = Set.of(
            "GET /api/v1/jogos/{jogoId}/participantes/meu-status",
            "DELETE /api/v1/jogos/{jogoId}/participantes/minha-solicitacao",
            "POST /api/v1/jogos/{jogoId}/participantes/solicitar");

    private static final Set<String> LISTAS_DE_FICHA = Set.of(
            "GET /api/v1/jogos/{jogoId}/fichas", "GET /api/v1/jogos/{jogoId}/fichas/minhas",
            "GET /api/v1/jogos/{jogoId}/companheiros");

    @Autowired private JdbcTemplate jdbc;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping rotas;

    enum Situacao { BANIDO, PENDENTE, REMOVIDO }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Situacao.class)
    @DisplayName("Toda rota do jogo recusa e nada é gravado")
    void rotasDoJogoRecusam(Situacao situacao) throws Exception {
        JogoParticipante doJogador = participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long ficha = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId()), jogo.getId());
        Long mensagem = criarEObterId("/api/v1/jogos/{j}/mural", "{\"titulo\":\"Aviso\",\"conteudo\":\"Texto\"}", jogo.getId());
        // Um atributo a mais no arquivo: se a importação passar, ela grava
        String exportado = JsonPath.parse(como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                        .andReturn().getResponse().getContentAsString())
                .set("$.atributos[0].nome", "Invasor").set("$.atributos[0].abreviacao", "INV").jsonString();
        sair(situacao);

        Map<String, String> corpos = corpos(ficha, exportado);
        Map<String, List<String>> antes = retrato();
        List<String> erros = new ArrayList<>();
        for (String rota : rotasDoJogo()) {
            String[] partes = rota.split(" ");
            String url = partes[1].replace("{jogoId}", jogo.getId().toString())
                    .replace("/jogos/{id}", "/jogos/" + jogo.getId())
                    .replace("{participanteId}", doJogador.getId().toString())
                    .replace("{grupoId}", mensagem.toString())
                    .replace("{cenaId}", mensagem.toString())
                    .replace("{id}", mensagem.toString());
            if (url.endsWith("/regras/efeito")) url += "?parte=ESSENCIA";
            if (url.endsWith("/regras/npc-valores")) url += "?nivel=1&renascimentos=0&ascensoes=0&dificuldadeId=1";
            var pedido = request(HttpMethod.valueOf(partes[0]), url);
            if (corpos.containsKey(rota)) pedido.content(corpos.get(rota));
            var resposta = como(mestre, pedido).andReturn().getResponse();
            // As listas de fichas respondem vazias a quem saiu, como já faziam ao jogador
            boolean listaVazia = LISTAS_DE_FICHA.contains(rota) && resposta.getStatus() == 200
                    && resposta.getContentAsString().equals("[]");
            if (resposta.getStatus() != 403 && !listaVazia) {
                erros.add(rota + " -> " + resposta.getStatus() + " " + resposta.getContentAsString());
            }
        }
        como(mestre, get("/api/v1/jogos/ativo")).andExpect(status().isNotFound());

        assertThat(erros).isEmpty();
        assertThat(retrato()).isEqualTo(antes);
    }

    private void sair(Situacao situacao) {
        JogoParticipante doMestre = participanteRepository
                .findByJogoIdAndUsuarioIdAndRole(jogo.getId(), mestre.getId(), RoleJogo.MESTRE).orElseThrow();
        if (situacao == Situacao.REMOVIDO) {
            doMestre.delete();
        } else {
            doMestre.setStatus(StatusParticipante.valueOf(situacao.name()));
        }
        participanteRepository.save(doMestre);
        sincronizar();
    }

    /** Exclusões por último, para as demais encontrarem o jogo mesmo quando a recusa falha. */
    private List<String> rotasDoJogo() {
        List<String> lista = new ArrayList<>();
        rotas.getHandlerMethods().forEach((info, handler) -> {
            if (handler.getBeanType().getPackageName().endsWith("controller.configuracao")) return;
            info.getPatternValues().stream()
                    .filter(c -> (c.contains("{jogoId}") || c.contains("/jogos/{id}"))
                            && !c.contains("/fichas/{") && !c.contains("{fichaId}"))
                    .forEach(c -> info.getMethodsCondition().getMethods()
                            .forEach(m -> lista.add(m.name() + " " + c)));
        });
        lista.removeIf(DE_QUEM_ESTA_FORA::contains);
        lista.sort(Comparator.comparing((String r) -> r.startsWith("DELETE")).thenComparing(r -> r));
        assertThat(lista).hasSizeGreaterThanOrEqualTo(30);
        return lista;
    }

    private Map<String, String> corpos(Long ficha, String exportado) {
        Map<String, String> corpos = new HashMap<>();
        corpos.put("POST /api/jogos/{jogoId}/config/habilidades/padrao", "{\"classeIds\":[1]}");
        corpos.put("PUT /api/v1/jogos/{id}", "{\"nome\":\"Tomado\"}");
        corpos.put("POST /api/v1/jogos/{id}/duplicar", "{\"novoNome\":\"Cópia do banido\"}");
        corpos.put("POST /api/v1/jogos/{id}/config/import", exportado);
        corpos.put("PUT /api/v1/jogos/{id}/regras", "{}");
        corpos.put("PUT /api/v1/jogos/{id}/regras/faixas-carga", "{\"faixas\":[]}");
        corpos.put("PUT /api/v1/jogos/{id}/regras/escada", "{}");
        corpos.put("PUT /api/v1/jogos/{id}/regras/npc-tabela", "{\"voltarAoPadrao\":true}");
        corpos.put("POST /api/v1/jogos/{id}/regras/renascimento/vantagens", "{\"simular\":false,\"vantagemIds\":[1]}");
        corpos.put("POST /api/v1/jogos/{id}/regras/requisitos-do-texto", "{\"simular\":false,\"vantagemIds\":[1]}");
        corpos.put("POST /api/v1/jogos/{jogoId}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Do banido\"}".formatted(jogo.getId()));
        corpos.put("POST /api/v1/jogos/{jogoId}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Do banido\"}".formatted(jogo.getId()));
        corpos.put("POST /api/v1/jogos/{jogoId}/condicoes/aplicar",
                "{\"fichaIds\":[%d],\"condicaoId\":1}".formatted(ficha));
        corpos.put("POST /api/v1/jogos/{jogoId}/condicoes/avancar-rodada",
                "{\"fichaIds\":[%d],\"acaoId\":\"rodada-banido\"}".formatted(ficha));
        corpos.put("POST /api/v1/jogos/{jogoId}/sessao/encerrar", "{\"atual\":0}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/mesa/rolagem-livre", "{\"livre\":true}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/entrar", "{}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/jogadas",
                "{\"chave\":\"do-banido-1\",\"tipo\":\"LIVRE\",\"livre\":{\"grupos\":[{\"faces\":20,\"quantos\":1}],\"soma\":0}}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/jogadas/{id}/mostrar", "{\"visibilidade\":\"ABERTA\"}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/jogadas/{id}/anular", "{\"motivo\":\"x\"}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/pedidos",
                "{\"chave\":\"do-banido-2\",\"fichaIds\":[%d],\"tipo\":\"LIVRE\",\"livre\":{\"grupos\":[{\"faces\":20,\"quantos\":1}],\"soma\":0}}"
                        .formatted(ficha));
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/pedidos/{id}/agora-nao", "{\"fichaId\":%d}".formatted(ficha));
        corpos.put("PUT /api/v1/jogos/{jogoId}/mesa/quero-rolar", "{\"quer\":true}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/danos",
                "{\"acaoId\":\"do-banido-3\",\"fichaId\":%d,\"valor\":1}".formatted(ficha));
        corpos.put("POST /api/v1/jogos/{jogoId}/mesa/danos/{id}/desfazer", "{\"acaoId\":\"do-banido-4\"}");
        corpos.put("POST /api/v1/jogos/{jogoId}/influencia/sessoes",
                "{\"data\":\"2026-01-01\",\"personagens\":[{\"fichaId\":%d}]}".formatted(ficha));
        corpos.put("PUT /api/v1/jogos/{jogoId}/influencia/config", "{}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/influencia/lancamentos/{id}", "{}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mural", "{\"titulo\":\"Do banido\",\"conteudo\":\"Texto\"}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/mural/{id}", "{\"titulo\":\"Trocado\",\"conteudo\":\"Texto\"}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/mural/{id}/fixado", "{\"fixado\":true}");
        corpos.put("POST /api/v1/jogos/{jogoId}/mural/lido", "{\"ate\":\"2026-01-01T00:00:00\"}");
        corpos.put("POST /api/v1/jogos/{jogoId}/ia/conexoes/chave", "{\"nome\":\"Do banido\",\"nivel\":\"PROPOR\",\"dias\":30}");
        String luta = "{\"ladoA\":{\"fichaIds\":[%d]},\"ladoB\":{\"fichaIds\":[%d]}}".formatted(ficha, ficha);
        corpos.put("POST /api/v1/jogos/{jogoId}/conflitos", luta);
        corpos.put("POST /api/v1/jogos/{jogoId}/conflitos/previa", luta);
        corpos.put("PUT /api/v1/jogos/{jogoId}/conflitos/config",
                "{\"iniciativa\":\"INI\",\"ataqueFisico\":\"BBA\",\"defesas\":[\"BLO\"],\"superSucesso\":true,"
                        + "\"erroFatal\":true,\"rodadas\":100,\"preparoMagia\":1,\"dadoMagia\":10}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/cena/npcs", "{\"fichaIds\":[%d],\"emCena\":true}".formatted(ficha));
        String grupo = "{\"nome\":\"Do banido\",\"cor\":\"#112233\",\"fichaIds\":[%d]}".formatted(ficha);
        corpos.put("POST /api/v1/jogos/{jogoId}/npc-grupos", grupo);
        corpos.put("PUT /api/v1/jogos/{jogoId}/npc-grupos/{grupoId}", grupo);
        corpos.put("PUT /api/v1/jogos/{jogoId}/npc-grupos/{grupoId}/cena", "{\"emCena\":true}");
        corpos.put("POST /api/v1/jogos/{jogoId}/cenas", "{\"nome\":\"Do banido\"}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/cenas/{cenaId}", "{\"nome\":\"Do banido\"}");
        corpos.put("PUT /api/v1/jogos/{jogoId}/cenas/mover", "{\"fichaIds\":[%d]}".formatted(ficha));
        return corpos;
    }

    /** Conteúdo de todas as tabelas, para provar que a recusa não deixou nada gravado. */
    private Map<String, List<String>> retrato() {
        sincronizar();
        Map<String, List<String>> tabelas = new TreeMap<>();
        for (String tabela : jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE LOWER(table_schema) = 'public'", String.class)) {
            // Sessão de outro teste fica no banco comum e sai como byte[], que nunca é igual a si mesmo
            if (!tabela.toLowerCase().endsWith("_aud") && !tabela.toLowerCase().startsWith("spring_session")) {
                tabelas.put(tabela, jdbc.queryForList("SELECT * FROM " + tabela).stream()
                        .map(linha -> new TreeMap<>(linha).toString()).sorted().toList());
            }
        }
        assertThat(tabelas.size()).isGreaterThan(20);
        return tabelas;
    }
}
