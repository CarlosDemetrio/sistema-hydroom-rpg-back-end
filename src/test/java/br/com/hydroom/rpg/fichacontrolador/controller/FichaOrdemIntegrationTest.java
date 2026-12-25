package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * As listas da ficha saem em ordemExibicao e depois nome. No H2 a ordem do banco é a da inclusão,
 * por isso a ordem cadastrada é invertida aqui; no PostgreSQL as linhas regravadas também mudam de lugar.
 */
@DisplayName("Ordem das listas da ficha")
class FichaOrdemIntegrationTest extends ContratoMvcTestBase {

    @Test
    @DisplayName("Resumo e listas seguem a ordem cadastrada, antes e depois de recalcular")
    void ordemCadastrada() throws Exception {
        List<String> atributos = inverter("AtributoConfig", "abreviacao");
        List<String> bonus = inverter("BonusConfig", "nome");
        List<String> aptidoes = inverter("AptidaoConfig", "nome");
        List<String> membros = inverter("MembroCorpoConfig", "nome");
        List<String> dados = inverter("DadoProspeccaoConfig", "nome");
        List<Long> aComprar = entityManager.createQuery("SELECT v.id FROM VantagemConfig v WHERE v.jogo.id = :jogo "
                        + "ORDER BY v.ordemExibicao, v.id", Long.class)
                .setParameter("jogo", jogo.getId()).setMaxResults(3).getResultList();
        List<String> vantagens = inverter("VantagemConfig", "nome");
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Aria\"}".formatted(jogo.getId()), jogo.getId());
        for (Long vantagem : aComprar) {
            entityManager.persist(FichaVantagem.builder().ficha(entityManager.getReference(Ficha.class, ficha))
                    .vantagemConfig(entityManager.getReference(VantagemConfig.class, vantagem))
                    .nivelAtual(1).custoPago(0).build());
        }

        for (int vez = 0; vez < 2; vez++) {
            Map<String, Object> atributosDoResumo = ler(ficha, "resumo", "$.atributosTotais");
            Map<String, Object> bonusDoResumo = ler(ficha, "resumo", "$.bonusTotais");
            assertThat(atributosDoResumo.keySet()).containsExactlyElementsOf(atributos);
            assertThat(bonusDoResumo.keySet()).containsExactlyElementsOf(bonus);
            assertThat(this.<List<String>>ler(ficha, "atributos", "$[*].atributoNome")).hasSameSizeAs(atributos);
            assertThat(this.<List<String>>ler(ficha, "atributos", "$[*].atributoAbreviacao"))
                    .containsExactlyElementsOf(atributos);
            assertThat(this.<List<String>>ler(ficha, "aptidoes", "$[*].aptidaoNome"))
                    .containsExactlyElementsOf(aptidoes);
            assertThat(this.<List<String>>ler(ficha, "estado-combate", "$.membros[*].nome"))
                    .containsExactlyElementsOf(membros);
            assertThat(this.<List<String>>ler(ficha, "prospeccao", "$[*].dadoNome"))
                    .containsExactlyElementsOf(dados);
            List<String> daFicha = ler(ficha, "vantagens", "$[*].nomeVantagem");
            assertThat(daFicha).hasSize(3)
                    .containsExactlyElementsOf(vantagens.stream().filter(daFicha::contains).toList());

            regravarPrimeiras(ficha);
            como(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":1000}")).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("Regravar uma linha da ficha não a muda de lugar")
    void regravadaFicaNoLugar() throws Exception {
        Long ficha = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Aria\"}".formatted(jogo.getId()), jogo.getId());
        List<String> antes = tudo(ficha);

        regravarPrimeiras(ficha);

        assertThat(tudo(ficha)).isEqualTo(antes);
    }

    private List<String> tudo(Long ficha) throws Exception {
        Map<String, Object> atributos = ler(ficha, "resumo", "$.atributosTotais");
        Map<String, Object> bonus = ler(ficha, "resumo", "$.bonusTotais");
        List<String> ordem = new java.util.ArrayList<>(atributos.keySet());
        ordem.addAll(bonus.keySet());
        ordem.addAll(this.<List<String>>ler(ficha, "estado-combate", "$.membros[*].nome"));
        ordem.addAll(this.<List<String>>ler(ficha, "prospeccao", "$[*].dadoNome"));
        return ordem;
    }

    /** No PostgreSQL, a linha regravada vai para o fim da tabela. */
    private void regravarPrimeiras(Long ficha) {
        for (String tabela : List.of("FichaAtributo", "FichaBonus", "FichaAptidao", "FichaVidaMembro",
                "FichaProspeccao")) {
            sincronizar();
            Long primeira = entityManager.createQuery("SELECT MIN(f.id) FROM " + tabela
                    + " f WHERE f.ficha.id = :ficha", Long.class).setParameter("ficha", ficha).getSingleResult();
            entityManager.createQuery("UPDATE " + tabela + " f SET f.updatedAt = CURRENT_TIMESTAMP WHERE f.id = :id")
                    .setParameter("id", primeira).executeUpdate();
        }
        for (String tabela : List.of("AtributoConfig", "BonusConfig", "AptidaoConfig", "MembroCorpoConfig",
                "DadoProspeccaoConfig")) {
            sincronizar();
            Long primeira = entityManager.createQuery("SELECT MIN(c.id) FROM " + tabela
                    + " c WHERE c.jogo.id = :jogo", Long.class).setParameter("jogo", jogo.getId()).getSingleResult();
            entityManager.createQuery("UPDATE " + tabela + " c SET c.updatedAt = CURRENT_TIMESTAMP WHERE c.id = :id")
                    .setParameter("id", primeira).executeUpdate();
        }
        sincronizar();
    }

    /** Inverte a ordem cadastrada, com os dois primeiros empatados para o nome desempatar. */
    private List<String> inverter(String tipo, String rotulo) {
        List<Object[]> linhas = entityManager.createQuery("SELECT c.id, c.nome, c." + rotulo + " FROM " + tipo
                        + " c WHERE c.jogo.id = :jogo ORDER BY c.ordemExibicao, c.id", Object[].class)
                .setParameter("jogo", jogo.getId()).getResultList();
        assertThat(linhas).hasSizeGreaterThan(2);
        int total = linhas.size();
        for (int i = 0; i < total; i++) {
            entityManager.createQuery("UPDATE " + tipo + " c SET c.ordemExibicao = :ordem WHERE c.id = :id")
                    .setParameter("ordem", Math.min(total - i, total - 1))
                    .setParameter("id", linhas.get(i)[0]).executeUpdate();
        }
        sincronizar();
        return linhas.stream()
                .sorted(java.util.Comparator
                        .<Object[]>comparingInt(l -> Math.min(total - linhas.indexOf(l), total - 1))
                        .thenComparing(l -> (String) l[1]))
                .map(l -> (String) l[2])
                .toList();
    }

    private <T> T ler(Long ficha, String rota, String caminho) throws Exception {
        String corpo = como(mestre, get("/api/v1/fichas/{f}/" + rota, ficha)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(corpo, caminho);
    }
}
