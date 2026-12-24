package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Jogos que já excluíram algo em uso: a leitura mostra "(excluído)" e o vínculo pode ser removido. */
@DisplayName("CT-40 - Referência já excluída aparece como (excluído)")
class ReferenciaExcluidaIntegrationTest extends ContratoMvcTestBase {

    private static final String API = "/api/v1/configuracoes/";
    private static final String EXCLUIDO = "(excluído)";

    private Long criar(String recurso, String campos) throws Exception {
        return criarEObterId(API + recurso, "{\"jogoId\":%d,%s}".formatted(jogo.getId(), campos));
    }

    private Long nomeado(String recurso, String nome) throws Exception {
        return criar(recurso, "\"nome\":\"%s\",\"ordemExibicao\":90".formatted(nome));
    }

    private Long vantagem(String nome, String extras) throws Exception {
        return criar("vantagens",
                "\"nome\":\"%s\",\"formulaCusto\":\"2\",\"nivelMaximo\":1,\"tipoVantagem\":\"VANTAGEM\"%s"
                        .formatted(nome, extras));
    }

    private Long atributo() throws Exception {
        return criar("atributos", "\"nome\":\"Zelo\",\"abreviacao\":\"ZEL\",\"ordemExibicao\":90");
    }

    private Long aptidao(Long tipo) throws Exception {
        return criar("aptidoes", "\"nome\":\"Apt BE3\",\"tipoAptidaoId\":" + tipo);
    }

    private void excluirPorFora(Class<? extends BaseEntity> tipo, Long id) {
        sincronizar();
        entityManager.find(tipo, id).delete();
        sincronizar();
    }

    private void listaMostraExcluido(String recurso, String caminho) throws Exception {
        como(mestre, get(API + recurso).param("jogoId", jogo.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath(caminho, hasItem(EXCLUIDO)));
    }

    private void subMostraExcluido(String url, String caminho, Object... vars) throws Exception {
        como(mestre, get(url, vars)).andExpect(status().isOk()).andExpect(jsonPath(caminho, hasItem(EXCLUIDO)));
    }

    private void removerVinculo(String url, Object... vars) throws Exception {
        como(mestre, delete(url, vars)).andExpect(status().isNoContent());
    }

    @Test
    void categoriaETipoDeAptidao() throws Exception {
        String categorias = "/api/jogos/%d/config/categorias-vantagem".formatted(jogo.getId());
        Long categoria = criarEObterId(categorias,
                "{\"jogoId\":%d,\"nome\":\"Cat BE3\"}".formatted(jogo.getId()));
        vantagem("Van BE3", ",\"categoriaVantagemId\":" + categoria);
        Long tipo = nomeado("tipos-aptidao", "Tipo BE3");
        aptidao(tipo);

        excluirPorFora(CategoriaVantagem.class, categoria);
        excluirPorFora(TipoAptidao.class, tipo);

        listaMostraExcluido("vantagens", "$[*].categoriaNome");
        listaMostraExcluido("aptidoes", "$[*].tipoAptidaoNome");
    }

    @Test
    void preRequisitos() throws Exception {
        Long van = vantagem("Van BE3", "");
        Long requisito = vantagem("Requisito BE3", "");
        Long raca = nomeado("racas", "Raca BE3");
        String url = API + "vantagens/{v}/prerequisitos";
        Long pr = criarEObterId(url, "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(requisito), van);
        criarEObterId(url, "{\"tipo\":\"RACA\",\"racaId\":%d}".formatted(raca), van);

        excluirPorFora(VantagemConfig.class, requisito);
        excluirPorFora(Raca.class, raca);

        subMostraExcluido(url, "$[*].requisitoNome", van);
        subMostraExcluido(url, "$[*].racaNome", van);
        como(mestre, get(API + "vantagens/{v}", van)).andExpect(status().isOk());
        removerVinculo(url + "/{pr}", van, pr);
    }

    @Test
    void efeitosDeVantagem() throws Exception {
        Long van = vantagem("Van BE3", "");
        Long atr = atributo();
        Long apt = aptidao(nomeado("tipos-aptidao", "Tipo BE3"));
        Long bon = criar("bonus", "\"nome\":\"Bonus BE3\",\"sigla\":\"BZZ\"");
        Long membro = criar("membros-corpo", "\"nome\":\"Cauda\",\"porcentagemVida\":0.1");
        String url = "/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos";
        String[] corpos = {
                "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d,\"valorFixo\":1}".formatted(atr),
                "{\"tipoEfeito\":\"BONUS_APTIDAO\",\"aptidaoAlvoId\":%d,\"valorFixo\":1}".formatted(apt),
                "{\"tipoEfeito\":\"BONUS_DERIVADO\",\"bonusAlvoId\":%d,\"valorFixo\":1}".formatted(bon),
                "{\"tipoEfeito\":\"BONUS_VIDA_MEMBRO\",\"membroAlvoId\":%d,\"valorFixo\":1}".formatted(membro)};
        Long efeito = null;
        for (String corpo : corpos) {
            efeito = criarEObterId(url, corpo, jogo.getId(), van);
        }

        excluirPorFora(AtributoConfig.class, atr);
        excluirPorFora(AptidaoConfig.class, apt);
        excluirPorFora(BonusConfig.class, bon);
        excluirPorFora(MembroCorpoConfig.class, membro);

        como(mestre, get(API + "vantagens").param("jogoId", jogo.getId().toString())).andExpect(status().isOk());
        String base = "$.efeitos[*].";
        for (String campo : new String[] {"atributoAlvoNome", "aptidaoAlvoNome", "bonusAlvoNome", "membroAlvoNome"}) {
            como(mestre, get(API + "vantagens/{v}", van)).andExpect(status().isOk())
                    .andExpect(jsonPath(base + campo, hasItem(EXCLUIDO)));
        }
        removerVinculo(url + "/{e}", jogo.getId(), van, efeito);
    }

    @Test
    void subRegistrosDeClasse() throws Exception {
        Long classe = nomeado("classes", "Classe BE3");
        Long apt = aptidao(nomeado("tipos-aptidao", "Tipo BE3"));
        Long bon = criar("bonus", "\"nome\":\"Bonus BE3\",\"sigla\":\"BZZ\"");
        Long van = vantagem("Van BE3", "");
        Long item = ((Number) ler(como(mestre, get(API + "itens").param("jogoId", jogo.getId().toString())),
                "$.content[0].id")).longValue();
        Long vinculoBonus = criarEObterId(API + "classes/{c}/bonus",
                "{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(bon), classe);
        Long vinculoAptidao = criarEObterId(API + "classes/{c}/aptidao-bonus",
                "{\"aptidaoId\":%d,\"bonus\":1}".formatted(apt), classe);
        String predefinidas = API + "classes/{c}/vantagens-predefinidas";
        Long predefinida = criarEObterId(predefinidas, "{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(van), classe);
        String equipamentos = API + "classes/{c}/equipamentos-iniciais";
        Long equipamento = criarEObterId(equipamentos,
                "{\"itemConfigId\":%d,\"obrigatorio\":true,\"quantidade\":1}".formatted(item), classe);

        excluirPorFora(BonusConfig.class, bon);
        excluirPorFora(AptidaoConfig.class, apt);
        excluirPorFora(VantagemConfig.class, van);
        excluirPorFora(ItemConfig.class, item);

        listaMostraExcluido("classes", "$[*].bonusConfig[*].bonusNome");
        listaMostraExcluido("classes", "$[*].aptidaoBonus[*].aptidaoNome");
        como(mestre, get(API + "classes/{c}", classe)).andExpect(status().isOk());
        subMostraExcluido(predefinidas, "$[*].vantagemConfigNome", classe);
        subMostraExcluido(equipamentos, "$[*].itemConfigNome", classe);
        removerVinculo(API + "classes/{c}/bonus/{v}", classe, vinculoBonus);
        removerVinculo(API + "classes/{c}/aptidao-bonus/{v}", classe, vinculoAptidao);
        removerVinculo(predefinidas + "/{v}", classe, predefinida);
        removerVinculo(equipamentos + "/{v}", classe, equipamento);
    }

    @Test
    void subRegistrosDeRacaEDificuldadeDeNpc() throws Exception {
        Long raca = nomeado("racas", "Raca BE3");
        Long classe = nomeado("classes", "Classe BE3");
        Long atr = atributo();
        Long van = vantagem("Van BE3", "");
        Long vinculoAtributo = criarEObterId(API + "racas/{r}/bonus-atributos",
                "{\"atributoId\":%d,\"bonus\":1}".formatted(atr), raca);
        Long vinculoClasse = criarEObterId(API + "racas/{r}/classes-permitidas",
                "{\"classeId\":%d}".formatted(classe), raca);
        String predefinidas = API + "racas/{r}/vantagens-predefinidas";
        Long predefinida = criarEObterId(predefinidas, "{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(van), raca);
        Long dificuldade = criar("npc-dificuldades", ("\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"ordemExibicao\":90,"
                + "\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":5}]").formatted(atr));

        excluirPorFora(AtributoConfig.class, atr);
        excluirPorFora(ClassePersonagem.class, classe);
        excluirPorFora(VantagemConfig.class, van);

        listaMostraExcluido("racas", "$[*].bonusAtributos[*].atributoNome");
        listaMostraExcluido("racas", "$[*].classesPermitidas[*].classeNome");
        como(mestre, get(API + "racas/{r}", raca)).andExpect(status().isOk());
        subMostraExcluido(predefinidas, "$[*].vantagemConfigNome", raca);
        listaMostraExcluido("npc-dificuldades", "$[*].valoresAtributo[*].atributoNome");
        como(mestre, get(API + "npc-dificuldades/{d}", dificuldade)).andExpect(status().isOk());
        removerVinculo(API + "racas/{r}/bonus-atributos/{v}", raca, vinculoAtributo);
        removerVinculo(API + "racas/{r}/classes-permitidas/{v}", raca, vinculoClasse);
        removerVinculo(predefinidas + "/{v}", raca, predefinida);
    }

    @Test
    @DisplayName("Exportar e duplicar o jogo com referência apagada não derruba")
    void exportarEDuplicar() throws Exception {
        String categorias = "/api/jogos/%d/config/categorias-vantagem".formatted(jogo.getId());
        Long categoria = criarEObterId(categorias, "{\"jogoId\":%d,\"nome\":\"Cat BE3\"}".formatted(jogo.getId()));
        Long requisito = vantagem("Requisito BE3", "");
        Long van = vantagem("Van BE3", ",\"categoriaVantagemId\":" + categoria);
        Long atr = atributo();
        Long tipo = nomeado("tipos-aptidao", "Tipo BE3");
        Long apt = aptidao(tipo);
        Long apt2 = criar("aptidoes", "\"nome\":\"Outra BE3\",\"tipoAptidaoId\":" + nomeado("tipos-aptidao", "Fica BE3"));
        Long bon = criar("bonus", "\"nome\":\"Bonus BE3\",\"sigla\":\"BZZ\"");
        Long classe = nomeado("classes", "Classe BE3");
        Long outraClasse = nomeado("classes", "Outra Classe BE3");
        Long raca = nomeado("racas", "Raca BE3");
        Long item = ((Number) ler(como(mestre, get(API + "itens").param("jogoId", jogo.getId().toString())),
                "$.content[0].id")).longValue();
        criarEObterId(API + "vantagens/{v}/prerequisitos",
                "{\"tipo\":\"VANTAGEM\",\"requisitoId\":%d}".formatted(requisito), van);
        criarEObterId("/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos",
                "{\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"atributoAlvoId\":%d,\"valorFixo\":1}".formatted(atr),
                jogo.getId(), van);
        criarEObterId(API + "classes/{c}/bonus", "{\"bonusId\":%d,\"valorPorNivel\":1}".formatted(bon), classe);
        criarEObterId(API + "classes/{c}/aptidao-bonus", "{\"aptidaoId\":%d,\"bonus\":1}".formatted(apt2), classe);
        criarEObterId(API + "classes/{c}/vantagens-predefinidas",
                "{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(requisito), classe);
        criarEObterId(API + "classes/{c}/equipamentos-iniciais",
                "{\"itemConfigId\":%d,\"obrigatorio\":true,\"quantidade\":1}".formatted(item), classe);
        criarEObterId(API + "racas/{r}/bonus-atributos", "{\"atributoId\":%d,\"bonus\":1}".formatted(atr), raca);
        criarEObterId(API + "racas/{r}/classes-permitidas", "{\"classeId\":%d}".formatted(outraClasse), raca);
        criar("npc-dificuldades", ("\"nome\":\"Chefe BE3\",\"foco\":\"FISICO\",\"ordemExibicao\":90,"
                + "\"valoresAtributo\":[{\"atributoId\":%d,\"valorBase\":5}]").formatted(atr));

        excluirPorFora(CategoriaVantagem.class, categoria);
        excluirPorFora(VantagemConfig.class, requisito);
        excluirPorFora(AtributoConfig.class, atr);
        excluirPorFora(TipoAptidao.class, tipo);
        excluirPorFora(AptidaoConfig.class, apt2);
        excluirPorFora(BonusConfig.class, bon);
        excluirPorFora(ClassePersonagem.class, outraClasse);
        excluirPorFora(ItemConfig.class, item);

        como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId())).andExpect(status().isOk());
        como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId()).content("{\"novoNome\":\"Copia BE3\"}"))
                .andExpect(status().isCreated());
    }
}
