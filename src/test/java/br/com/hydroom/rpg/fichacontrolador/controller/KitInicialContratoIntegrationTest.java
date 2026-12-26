package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.ImagemDoCadastro;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Contrato HTTP do kit inicial")
class KitInicialContratoIntegrationTest extends ContratoMvcTestBase {

    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ItemConfigRepository itemRepository;

    @Test
    @DisplayName("Kit da raça é do Mestre; o jogador lê, escolhe e equipa o kit da própria ficha")
    void contrato() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long classe = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals("Warlock")).findFirst().orElseThrow().getId();
        Long raca = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        Long item = itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        String linha = "{\"itemConfigId\":%d,\"obrigatorio\":true,\"quantidade\":1}".formatted(item);
        String racas = "/api/v1/configuracoes/racas/{r}/equipamentos-iniciais";

        como(jogador, post(racas, raca).content(linha)).andExpect(status().isForbidden());
        como(mestre, post(racas, raca).content("{\"itemConfigId\":%d,\"obrigatorio\":false}".formatted(item)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.grupoEscolha").value("Informe o grupo de escolha"));
        gravar("raca-post", como(mestre, post(racas, raca).content(linha)).andExpect(status().isCreated()));
        como(jogador, get(racas, raca)).andExpect(status().isOk()).andExpect(jsonPath("$[0].racaId").value(raca));

        // O kit da classe pronta tem um grupo só: o contrato mostra dois
        for (ItemConfig opcao : itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).subList(1, 3)) {
            como(mestre, post("/api/v1/configuracoes/classes/{c}/equipamentos-iniciais", classe)
                    .content("{\"itemConfigId\":%d,\"obrigatorio\":false,\"grupoEscolha\":2,\"quantidade\":1}"
                            .formatted(opcao.getId())))
                    .andExpect(status().isCreated());
        }
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Bruna\",\"classeId\":%d,\"racaId\":%d,\"isNpc\":false}"
                        .formatted(jogo.getId(), classe, raca),
                jogo.getId());
        como(mestre, put("/api/v1/fichas/{f}", ficha).content("{}")).andExpect(status().isOk());
        String kit = "/api/v1/fichas/{f}/kit-inicial";
        ResultActions antes = como(mestre, get(kit, ficha)).andExpect(status().isOk())
                .andExpect(jsonPath("$.temKit").value(true))
                .andExpect(jsonPath("$.pendencias.length()").value(2));
        gravar("get", antes);

        Number fixo = ler(antes, "$.fixos[0].equipamentoId");
        Number opcao1 = ler(antes, "$.grupos[0].opcoes[0].equipamentoId");
        Number opcao2 = ler(antes, "$.grupos[1].opcoes[0].equipamentoId");
        String pedido = """
                {"escolhas":[{"origem":"CLASSE","equipamentoId":%d},{"origem":"CLASSE","equipamentoId":%d}],
                 "equipados":[{"origem":"CLASSE","equipamentoId":%d}]}""".formatted(
                opcao1.longValue(), opcao2.longValue(), fixo.longValue());
        como(mestre, put(kit, ficha).content("{\"escolhas\":[{\"origem\":\"CLASSE\"}]}"))
                .andExpect(status().isBadRequest());
        gravar("put", como(mestre, put(kit, ficha).content(pedido)).andExpect(status().isOk())
                .andExpect(jsonPath("$.pendencias.length()").value(0))
                .andExpect(jsonPath("$.fixos[0].equipado").value(true)));

        como(jogador, get(kit, ficha)).andExpect(status().isForbidden());
        gravar("put-422", como(mestre, put(kit, ficha)
                .content("{\"escolhas\":[{\"origem\":\"RACA\",\"equipamentoId\":999999}]}"))
                .andExpect(status().isUnprocessableEntity()));
    }

    @Test
    @DisplayName("Kit e pacote de regras levam a foto do item, sem consulta a mais")
    void foto() throws Exception {
        Long classe = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals("Warlock")).findFirst().orElseThrow().getId();
        Long raca = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        List<ItemConfig> itens = itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        Long comFoto = itens.getFirst().getId();
        Long semFoto = itens.get(1).getId();
        for (Long item : List.of(comFoto, semFoto)) {
            como(mestre, post("/api/v1/configuracoes/racas/{r}/equipamentos-iniciais", raca)
                    .content("{\"itemConfigId\":%d,\"obrigatorio\":true,\"quantidade\":1}".formatted(item)))
                    .andExpect(status().isCreated());
        }
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Bruna\",\"classeId\":%d,\"racaId\":%d,\"isNpc\":false}"
                        .formatted(jogo.getId(), classe, raca),
                jogo.getId());
        String kit = "/api/v1/fichas/{f}/kit-inicial";
        String pacote = "/api/v1/jogos/{j}/pacote-regras";
        long consultasDoKit = consultas(get(kit, ficha));
        long consultasDoPacote = consultas(get(pacote, jogo.getId()));

        for (ItemConfig item : itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId())) {
            if (!item.getId().equals(semFoto)) {
                item.setImagem(new ImagemDoCadastro("cadastros/item-" + item.getId() + ".png", null));
            }
        }
        sincronizar();
        pacotesProntos.limpar();

        assertThat(consultas(get(kit, ficha))).isEqualTo(consultasDoKit);
        assertThat(consultas(get(pacote, jogo.getId()))).isEqualTo(consultasDoPacote);
        for (ItemConfig item : itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).subList(2, 8)) {
            como(mestre, post("/api/v1/configuracoes/racas/{r}/equipamentos-iniciais", raca)
                    .content("{\"itemConfigId\":%d,\"obrigatorio\":true,\"quantidade\":1}".formatted(item.getId())))
                    .andExpect(status().isCreated());
        }
        // Nem com mais itens no kit
        assertThat(consultas(get(kit, ficha))).isEqualTo(consultasDoKit);
        assertThat(consultas(get(pacote, jogo.getId()))).isEqualTo(consultasDoPacote);

        String url = "/api/v1/configuracoes/itens/" + comFoto + "/imagem/arquivo?v=";
        ResultActions doKit = como(mestre, get(kit, ficha)).andExpect(status().isOk());
        assertThat(this.<List<String>>ler(doKit, "$.fixos[?(@.itemConfigId == " + comFoto + ")].imagem.url"))
                .isNotEmpty().allMatch(u -> u.startsWith(url));
        assertThat(this.<List<Object>>ler(doKit, "$.fixos[?(@.itemConfigId == " + semFoto + ")].imagem"))
                .isNotEmpty().containsOnlyNulls();
        ResultActions doPacote = como(mestre, get(pacote, jogo.getId())).andExpect(status().isOk());
        assertThat(this.<List<String>>ler(doPacote, "$.racaEquipamentos[?(@.itemConfigId == " + comFoto + ")].imagem.url"))
                .singleElement().asString().startsWith(url);
        assertThat(this.<List<Object>>ler(doPacote, "$.racaEquipamentos[?(@.itemConfigId == " + semFoto + ")].imagem"))
                .containsExactly((Object) null);
        assertThat(this.<List<Object>>ler(doPacote, "$.classeEquipamentos[*].imagem.url")).isNotEmpty();
    }

    private long consultas(MockHttpServletRequestBuilder pedido) throws Exception {
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        pacotesProntos.limpar();
        idas.clear();
        como(mestre, pedido).andExpect(status().isOk());
        return idas.getPrepareStatementCount();
    }

    private static void gravar(String nome, ResultActions resposta) throws Exception {
        Path pasta = Path.of(System.getProperty("java.io.tmpdir"), "kit-json");
        Files.createDirectories(pasta);
        Files.writeString(pasta.resolve(nome + ".json"),
                resposta.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
