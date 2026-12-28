package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Do NPC o jogador só recebe nome e imagens, por qualquer caminho e mesmo com liberação individual. */
@DisplayName("NPC: varredura das rotas do jogador, procurando qualquer dado além do nome")
class NpcSoNomeEImagemVarreduraTest extends ContratoMvcTestBase {

    /** Todo texto do NPC leva o prefixo; todo número marcado fica nesta faixa. */
    private static final String MARCA = "QZMARCA";
    private static final Pattern MARCADO = Pattern.compile(MARCA + "|(?<![\\d.])731\\d{4}(?!\\d)");

    @Autowired @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping rotas;

    private Long npc;
    private Long personagem;
    private Long imagem;
    private Long conflito;
    private int numero = 7310000;

    @BeforeEach
    void plantar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        personagem = ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(jogo.getId()))), "$.id")).longValue();
        npc = criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Vilao\",\"visivelGlobalmente\":true,\"descricao\":\"%s-descricao\",\"tags\":[\"%s-tag\"]}"
                        .formatted(jogo.getId(), MARCA, MARCA), jogo.getId());
        Long itemConfig = primeiro("ItemConfig");
        como(mestre, post("/api/v1/fichas/{f}/itens", npc)
                .content("{\"itemConfigId\":%d,\"quantidade\":1,\"forcarAdicao\":true}".formatted(itemConfig)));
        como(mestre, put("/api/v1/jogos/{j}/cena/npcs", jogo.getId())
                .content("{\"fichaIds\":[%d],\"emCena\":true}".formatted(npc)));
        marcarTudo();
    }

    private void marcarTudo() {
        sincronizar();
        Ficha ficha = entityManager.find(Ficha.class, npc);
        ficha.setXp((long) proximo());
        ficha.setNivel(proximo());
        ficha.setStatus(FichaStatus.ATIVA);

        doNpc(FichaAtributo.class).forEach(a -> {
            a.setBase(proximo());
            a.setTotal(proximo());
        });
        doNpc(FichaAptidao.class).forEach(a -> {
            a.setBase(proximo());
            a.setTotal(proximo());
        });
        doNpc(FichaBonus.class).forEach(b -> {
            b.setOutros(proximo());
            b.setTotal(proximo());
        });
        doNpc(FichaVida.class).forEach(v -> {
            v.setVidaTotal(7319000);
            v.setVidaAtual(7318999);
        });
        doNpc(FichaEssencia.class).forEach(e -> {
            e.setTotal(7319001);
            e.setEssenciaAtual(7318998);
        });
        doNpc(FichaAmeaca.class).forEach(a -> a.setTotal(proximo()));
        doNpc(FichaProspeccao.class).forEach(p -> p.setQuantidade(proximo()));
        doNpc(FichaItem.class).forEach(i -> {
            i.setNome(MARCA + "-item");
            i.setNotas(MARCA + "-notas");
        });

        entityManager.persist(FichaHabilidade.builder().ficha(ficha).nome(MARCA + "-habilidade")
                .descricao(MARCA + "-habilidade-texto").custoEssencia(proximo()).build());
        FichaTitulo titulo = FichaTitulo.builder().ficha(ficha).nome(MARCA + "-titulo").build();
        entityManager.persist(titulo);
        ficha.setTituloExibidoAvulsoId(titulo.getId());
        entityManager.persist(FichaAnotacao.builder().ficha(ficha)
                .autor(entityManager.getReference(Usuario.class, mestre.getId()))
                .titulo(MARCA + "-anotacao").conteudo(MARCA + "-conteudo").tipoAnotacao(TipoAnotacao.MESTRE)
                .visivelParaJogador(true).visivelParaTodos(true).build());
        entityManager.persist(FichaAjuste.builder().ficha(ficha).alvo(AlvoEfeito.VIDA).valor(proximo())
                .nome(MARCA + "-ajuste").categoria(CategoriaAjuste.values()[0]).build());
        entityManager.persist(FichaMoeda.builder().fichaId(npc).moedaId(primeiro("MoedaConfig"))
                .quantidade(proximo()).build());
        entityManager.persist(FichaCondicao.builder().ficha(ficha)
                .condicao(entityManager.getReference(CondicaoConfig.class, primeiro("CondicaoConfig")))
                .duracaoTipo(DuracaoCondicao.RODADAS).rodadasRestantes(proximo()).acumulos(1).build());

        FichaImagem rosto = FichaImagem.builder().ficha(ficha).chave("npc-" + UUID.randomUUID())
                .tipoImagem(TipoImagem.AVATAR).titulo(MARCA + "-imagem").build();
        entityManager.persist(rosto);
        imagem = rosto.getId();

        Conflito luta = Conflito.builder().jogoId(jogo.getId()).nomeA(MARCA + "-lado").nomeB("B")
                .vencedor(VencedorConflito.A).rodadas(1).participantes(new ArrayList<>())
                .busca("vilao").estado(EstadoConflito.NAO_APLICADO).build();
        entityManager.persist(luta);
        conflito = luta.getId();
        sincronizar();
    }

    @Test
    @DisplayName("Visível a todos: nada além do nome e das imagens sai para o jogador")
    void visivelATodos() throws Exception {
        assertThat(varrer(jogador)).isEmpty();
    }

    @Test
    @DisplayName("Com liberação individual: continua sendo só nome e imagens")
    void comLiberacaoIndividual() throws Exception {
        liberar();
        assertThat(varrer(jogador)).isEmpty();
    }

    @Test
    @DisplayName("Escondido e liberado ao jogador: só nome e imagens")
    void escondidoLiberado() throws Exception {
        como(mestre, patch("/api/v1/fichas/{f}/visibilidade/global", npc).content("{\"visivelGlobalmente\":false}"));
        liberar();
        assertThat(varrer(jogador)).isEmpty();
    }

    @Test
    @DisplayName("Gravações recusadas não devolvem dado do NPC na mensagem")
    void errosNaoContam() throws Exception {
        liberar();
        List<String> vazou = new ArrayList<>();
        for (var rota : rotas.getHandlerMethods().keySet()) {
            for (String padrao : rota.getPatternValues()) {
                if (!padrao.startsWith("/api/v1/fichas/{")) {
                    continue;
                }
                for (RequestMethod metodo : rota.getMethodsCondition().getMethods()) {
                    if (metodo == RequestMethod.GET) {
                        continue;
                    }
                    String url = padrao.replaceFirst("\\{(id|fichaId)}", npc.toString())
                            .replaceAll("\\{[^}]+}", imagem.toString());
                    var resposta = como(jogador, request(HttpMethod.valueOf(metodo.name()), url).content("{}"))
                            .andReturn().getResponse();
                    if (MARCADO.matcher(resposta.getContentAsString(StandardCharsets.UTF_8)).find()) {
                        vazou.add(metodo + " " + url);
                    }
                }
            }
        }
        assertThat(vazou).isEmpty();
    }

    @Test
    @DisplayName("O Mestre continua lendo os números")
    void mestreContinuaVendo() throws Exception {
        assertThat(varrer(mestre)).anyMatch(v -> v.endsWith("/api/v1/fichas/" + npc))
                .anyMatch(v -> v.endsWith("/fichas/" + npc + "/resumo"));
    }

    /** Todas as rotas GET do sistema, com cada id que o jogador poderia tentar. */
    private SortedSet<String> varrer(Usuario quem) throws Exception {
        List<Long> ids = List.of(jogo.getId(), npc, personagem, imagem, conflito);
        Set<String> urls = new TreeSet<>();
        rotas.getHandlerMethods().keySet().stream()
                .filter(r -> r.getMethodsCondition().getMethods().contains(RequestMethod.GET))
                .flatMap(r -> r.getPatternValues().stream())
                .filter(p -> p.startsWith("/api") && !p.equals("/api/v1/eventos"))
                .forEach(p -> {
                    for (Long dono : ids) {
                        for (Long id : ids) {
                            urls.add(p.replace("{jogoId}", jogo.getId().toString())
                                    .replace("{fichaId}", dono.toString())
                                    .replaceAll("\\{[^}]+}", id.toString()));
                        }
                    }
                });
        assertThat(urls).hasSizeGreaterThan(100);
        SortedSet<String> vazou = new TreeSet<>();
        for (String url : urls) {
            var resposta = como(quem, get(url).param("jogoId", jogo.getId().toString())
                    .param("texto", "qzmarca").param("busca", "vilao")).andReturn().getResponse();
            var achado = MARCADO.matcher(resposta.getContentAsString(StandardCharsets.UTF_8));
            if (achado.find()) {
                vazou.add(resposta.getStatus() + " " + achado.group() + " " + url);
            }
        }
        // O fim da linha é o endereço: quem confere o Mestre procura por ele
        return vazou;
    }

    private void liberar() throws Exception {
        como(mestre, post("/api/v1/fichas/{id}/visibilidade", npc)
                .content("{\"jogadoresIds\":[%d]}".formatted(jogador.getId())));
    }

    private int proximo() {
        return ++numero;
    }

    private <T> List<T> doNpc(Class<T> tipo) {
        return entityManager.createQuery("SELECT e FROM " + tipo.getSimpleName() + " e WHERE e.ficha.id = :f", tipo)
                .setParameter("f", npc).getResultList();
    }

    private Long primeiro(String tipo) {
        return entityManager.createQuery("SELECT c.id FROM " + tipo + " c WHERE c.jogo.id = :jogo ORDER BY c.id",
                Long.class).setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
    }
}
