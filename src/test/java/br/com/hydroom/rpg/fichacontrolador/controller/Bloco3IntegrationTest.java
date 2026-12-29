package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-3 bloco 3")
class Bloco3IntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";

    @BeforeEach
    void aprovarJogador() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
    }

    private Long criar(String recurso, String campos) throws Exception {
        var resposta = como(mestre, post(API + recurso).content("{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos)))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private Long vantagem(String nome) throws Exception {
        return criar("vantagens", "\"nome\":\"%s\",\"formulaCusto\":\"0\",\"nivelMaximo\":1,\"ordemExibicao\":90"
                .formatted(nome));
    }

    private Long primeiro(String recurso) throws Exception {
        return ((Number) ler(como(mestre, get(API + recurso).param("jogoId", jogo.getId().toString())), "$[0].id"))
                .longValue();
    }

    private Long ficha() throws Exception {
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId())))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    /** Ficha com tudo o que o concluir exige. */
    private Long fichaCompleta() throws Exception {
        String corpo = "{\"jogoId\":%d,\"nome\":\"Heroi\",\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,"
                + "\"indoleId\":%d,\"presencaId\":%d}";
        var resposta = como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(corpo.formatted(
                jogo.getId(), primeiro("racas"), criar("classes", "\"nome\":\"Neutra\",\"ordemExibicao\":90"),
                primeiro("generos"), primeiro("indoles"), primeiro("presencas"))))
                .andExpect(status().isCreated());
        return ((Number) ler(resposta, "$.id")).longValue();
    }

    private RequestPostProcessor logado(Usuario usuario) {
        return authentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))));
    }

    @Test
    @DisplayName("Insólitus sem fórmula grava 0 e vantagem sem tipo é VANTAGEM")
    void insolitusETipoPadrao() throws Exception {
        String insolitus = "{\"jogoId\":%d,\"nome\":\"Dom BE3\",\"nivelMaximo\":1,\"tipoVantagem\":\"INSOLITUS\"%s}";
        var criada = como(mestre, post(API + "vantagens").content(insolitus.formatted(jogo.getId(), "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formulaCusto").value("0"));
        Long id = ((Number) ler(criada, "$.id")).longValue();
        como(mestre, put(API + "vantagens/{id}", id).content("{\"formulaCusto\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formulaCusto").value("0"));

        Long comum = vantagem("Comum BE3");
        como(mestre, get(API + "vantagens/{id}", comum)).andExpect(jsonPath("$.tipoVantagem").value("VANTAGEM"));
        como(mestre, post(API + "vantagens")
                .content("{\"jogoId\":%d,\"nome\":\"Sem custo\",\"nivelMaximo\":1}".formatted(jogo.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Valor da dificuldade de NPC traz a abreviação do atributo")
    void abreviacaoNaDificuldade() throws Exception {
        Long atributo = criar("atributos", "\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\",\"ordemExibicao\":90");
        Long id = criar("npc-dificuldades", ("\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"ordemExibicao\":90,"
                + "\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":5}]").formatted(atributo));
        como(mestre, get(API + "npc-dificuldades/{id}", id))
                .andExpect(jsonPath("$.valoresAtributo[0].atributoAbreviacao").value("ZEL"));
    }

    @Test
    @DisplayName("Mínimo maior que máximo: 422 no criar e no atualizar; iguais passam")
    void faixaDeAtributo() throws Exception {
        String mensagem = "O valor mínimo não pode ser maior que o máximo";
        como(mestre, post(API + "atributos").content(("{\"jogoId\":%d,\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\","
                + "\"valorMinimo\":50,\"valorMaximo\":5,\"ordemExibicao\":90}").formatted(jogo.getId())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(mensagem));
        Long id = criar("atributos", "\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\",\"valorMinimo\":5,"
                + "\"valorMaximo\":5,\"ordemExibicao\":90");
        como(mestre, put(API + "atributos/{id}", id).content("{\"valorMinimo\":6,\"valorMaximo\":5}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(mensagem));
    }

    @Test
    @DisplayName("Reordenar sem a ordem, tipo de conteúdo errado e upload sem arquivo são erro do cliente")
    void errosDoCliente() throws Exception {
        como(mestre, put(API + "atributos/reordenar").param("jogoId", jogo.getId().toString())
                .content("{\"itens\":[{\"id\":%d}]}".formatted(primeiro("atributos"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Ordem de exibição é obrigatória")));

        MockHttpServletRequestBuilder texto = post(API + "atributos").contentType("text/plain").content("x");
        mockMvc.perform(texto.with(logado(mestre))).andExpect(status().isUnsupportedMediaType());

        Long ficha = ficha();
        sincronizar();
        mockMvc.perform(multipart("/api/v1/fichas/{f}/imagens", ficha).param("tipoImagem", "GALERIA")
                        .with(logado(mestre)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Ficha que ficou devendo pontos mostra o saldo negativo, salva e não gasta mais")
    void saldoNegativo() throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"jogadorRedistribuiPontos\":true}"))
                .andExpect(status().isOk());
        Long ficha = fichaCompleta();
        var resumo = como(jogador, get("/api/v1/fichas/{f}/resumo", ficha));
        int atributos = ler(resumo, "$.pontosAtributoDisponiveis");
        int aptidoes = ler(resumo, "$.pontosAptidaoDisponiveis");
        assertThat(atributos).isPositive();
        assertThat(aptidoes).isPositive();
        Long atributo = primeiro("atributos");
        Long aptidao = primeiro("aptidoes");
        String corpoAtributo = "[{\"atributoConfigId\":" + atributo + ",\"base\":%d}]";
        String corpoAptidao = "[{\"aptidaoConfigId\":" + aptidao + ",\"base\":%d}]";
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(corpoAtributo.formatted(atributos)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha).content(corpoAptidao.formatted(aptidoes)))
                .andExpect(status().isOk());

        preencherAparencia(ficha);
        como(jogador, put("/api/v1/fichas/{f}/completar", ficha)).andExpect(status().isOk());

        var niveis = como(mestre, get(API + "niveis").param("jogoId", jogo.getId().toString()));
        List<Integer> ids = ler(niveis, "$[?(@.nivel <= 1)].id");
        for (Integer id : ids) {
            como(mestre, put(API + "niveis/{id}", id).content("{\"pontosAtributo\":0,\"pontosAptidao\":0}"))
                    .andExpect(status().isOk());
        }

        como(jogador, get("/api/v1/fichas/{f}/resumo", ficha))
                .andExpect(jsonPath("$.pontosAtributoDisponiveis").value(-atributos))
                .andExpect(jsonPath("$.pontosAptidaoDisponiveis").value(-aptidoes));
        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"nome\":\"Outro nome\"}"))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(corpoAtributo.formatted(atributos)))
                .andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(corpoAtributo.formatted(atributos + 1)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha).content(corpoAptidao.formatted(aptidoes + 1)))
                .andExpect(status().isUnprocessableEntity());
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha).content(corpoAtributo.formatted(atributos - 1)))
                .andExpect(status().isOk());
        como(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":100000}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Vantagem comprada que perdeu o requisito aparece irregular, com o nome do que falta")
    void vantagemIrregular() throws Exception {
        Long requisito = vantagem("Base BE3");
        Long dependente = vantagem("Alta BE3");
        como(mestre, post(API + "vantagens/{v}/prerequisitos", dependente)
                .content("{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(requisito)))
                .andExpect(status().isCreated());
        Long ficha = ficha();
        String comprar = "{\"vantagemConfigId\":%d}";
        var base = como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha).content(comprar.formatted(requisito)))
                .andExpect(status().isCreated());
        Long baseNaFicha = ((Number) ler(base, "$.id")).longValue();
        como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha).content(comprar.formatted(dependente)))
                .andExpect(status().isCreated());

        String linha = "$[?(@.vantagemConfigId == " + dependente + ")]";
        como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(jsonPath(linha + ".irregular").value(hasItem(false)));
        como(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", ficha, baseNaFicha))
                .andExpect(status().is2xxSuccessful());

        como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(jsonPath(linha + ".irregular").value(hasItem(true)))
                .andExpect(jsonPath(linha + ".motivos[*]").value(hasItem(containsString("Base BE3"))));
        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"nome\":\"Segue salvando\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Item do catálogo e customizado voltam com a raridade; item sem raridade, com nulo")
    void raridadeDoItem() throws Exception {
        Long raridade = criar("raridades-item", "\"nome\":\"Rara BE3\",\"cor\":\"#112233\","
                + "\"podeJogadorAdicionar\":true,\"ordemExibicao\":90");
        Long tipo = criar("tipos-item", "\"nome\":\"Tipo BE3\",\"categoria\":\"ARMA\",\"ordemExibicao\":90");
        Long item = criar("itens", ("\"nome\":\"Item BE3\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,"
                + "\"nivelMinimo\":1,\"ordemExibicao\":90").formatted(raridade, tipo));
        Long ficha = ficha();

        como(mestre, post("/api/v1/fichas/{f}/itens", ficha)
                .content("{\"itemConfigId\":%d}".formatted(item)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.raridadeNome").value("Rara BE3"));
        como(mestre, post("/api/v1/fichas/{f}/itens/customizado", ficha)
                .content("{\"nome\":\"Amuleto\",\"raridadeId\":%d,\"peso\":1}".formatted(raridade)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.raridadeCor").value("#112233"));
        // A API exige raridade no customizado: sem ela só há registro antigo
        sincronizar();
        entityManager.persist(FichaItem.builder().ficha(entityManager.getReference(Ficha.class, ficha))
                .nome("Zzz antigo").peso(BigDecimal.ONE).quantidade(1).build());

        var lista = como(jogador, get("/api/v1/fichas/{f}/itens", ficha)).andExpect(status().isOk());
        List<String> raridades = ler(lista, "$..raridadeNome");
        assertThat(raridades).containsExactlyInAnyOrder("Rara BE3", "Rara BE3", null);
    }
}
