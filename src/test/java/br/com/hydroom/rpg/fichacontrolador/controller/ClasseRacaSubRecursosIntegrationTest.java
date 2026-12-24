package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("CT-02 - Sub-recursos de Classes e Raças")
class ClasseRacaSubRecursosIntegrationTest extends ContratoMvcTestBase {

    private static final String CLASSES = "/api/v1/configuracoes/classes";
    private static final String RACAS = "/api/v1/configuracoes/racas";

    private Long primeiroId(String recurso) throws Exception {
        var lista = como(mestre, get("/api/v1/configuracoes/" + recurso).param("jogoId", jogo.getId().toString()));
        return ((Number) ler(lista, "$[0].id")).longValue();
    }

    private Long novaClasse() throws Exception {
        return criarEObterId(CLASSES, "{\"jogoId\":%d,\"nome\":\"Classe CT02\",\"ordemExibicao\":99}".formatted(jogo.getId()));
    }

    private Long novaRaca() throws Exception {
        return criarEObterId(RACAS, "{\"jogoId\":%d,\"nome\":\"Raca CT02\",\"ordemExibicao\":99}".formatted(jogo.getId()));
    }

    private void exercitar(String base, Long donoId, String sub, String corpo, String campoId, Long valor) throws Exception {
        String url = base + "/{id}/" + sub;
        Long itemId = criarEObterId(url, corpo, donoId);

        como(mestre, get(url, donoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0]." + campoId).value(valor));
        como(jogador, post(url, donoId).content(corpo)).andExpect(status().isForbidden());
        como(mestre, delete(url + "/{itemId}", donoId, itemId)).andExpect(status().isNoContent());
        como(mestre, get(url, donoId)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void bonusDeClasse() throws Exception {
        Long bonusId = primeiroId("bonus");
        exercitar(CLASSES, novaClasse(), "bonus",
                "{\"bonusId\":%d,\"valorPorNivel\":1.5}".formatted(bonusId), "bonusId", bonusId);
    }

    @Test
    void bonusDeAptidaoDeClasse() throws Exception {
        Long aptidaoId = primeiroId("aptidoes");
        exercitar(CLASSES, novaClasse(), "aptidao-bonus",
                "{\"aptidaoId\":%d,\"bonus\":2}".formatted(aptidaoId), "aptidaoId", aptidaoId);
    }

    @Test
    void bonusDeAtributoDeRaca() throws Exception {
        Long atributoId = primeiroId("atributos");
        exercitar(RACAS, novaRaca(), "bonus-atributos",
                "{\"atributoId\":%d,\"bonus\":-1}".formatted(atributoId), "atributoId", atributoId);
    }

    @Test
    void classesPermitidasDeRaca() throws Exception {
        Long classeId = novaClasse();
        exercitar(RACAS, novaRaca(), "classes-permitidas",
                "{\"classeId\":%d}".formatted(classeId), "classeId", classeId);
    }

    private void excluirReferenciaEListarVazio(
            String base, Long donoId, String sub, String corpo, Class<? extends BaseEntity> tipo, Long referenciaId)
            throws Exception {
        String url = base + "/{id}/" + sub;
        criarEObterId(url, corpo, donoId);
        // Jogo antigo: excluído antes de a API passar a recusar o que está em uso.
        entityManager.find(tipo, referenciaId).delete();
        como(mestre, get(url, donoId)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void referenciaExcluidaSaiDaListaDaClasse() throws Exception {
        Long bonusId = primeiroId("bonus");
        Long aptidaoId = primeiroId("aptidoes");
        Long classeId = novaClasse();
        excluirReferenciaEListarVazio(CLASSES, classeId, "bonus",
                "{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(bonusId), BonusConfig.class, bonusId);
        excluirReferenciaEListarVazio(CLASSES, criarEObterId(CLASSES,
                "{\"jogoId\":%d,\"nome\":\"Classe CT02 b\",\"ordemExibicao\":98}".formatted(jogo.getId())), "aptidao-bonus",
                "{\"aptidaoId\":%d,\"bonus\":1}".formatted(aptidaoId), AptidaoConfig.class, aptidaoId);
    }

    @Test
    void referenciaExcluidaSaiDaListaDaRaca() throws Exception {
        Long atributoId = primeiroId("atributos");
        Long classeId = novaClasse();
        Long racaId = novaRaca();
        excluirReferenciaEListarVazio(RACAS, racaId, "bonus-atributos",
                "{\"atributoId\":%d,\"bonus\":1}".formatted(atributoId), AtributoConfig.class, atributoId);
        excluirReferenciaEListarVazio(RACAS, criarEObterId(RACAS,
                "{\"jogoId\":%d,\"nome\":\"Raca CT02 b\",\"ordemExibicao\":98}".formatted(jogo.getId())), "classes-permitidas",
                "{\"classeId\":%d}".formatted(classeId), ClassePersonagem.class, classeId);
    }

    @Test
    void reordenarClassesERacas() throws Exception {
        for (String base : new String[]{CLASSES, RACAS}) {
            Long id = base.equals(CLASSES) ? novaClasse() : novaRaca();
            como(mestre, put(base + "/reordenar").param("jogoId", jogo.getId().toString())
                    .content("{\"itens\":[{\"id\":%d,\"ordemExibicao\":0}]}".formatted(id)))
                    .andExpect(status().isNoContent());
            como(mestre, get(base + "/{id}", id)).andExpect(jsonPath("$.ordemExibicao").value(0));
        }
    }
}
