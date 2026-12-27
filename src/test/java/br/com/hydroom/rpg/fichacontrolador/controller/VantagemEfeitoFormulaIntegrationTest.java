package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-57 - Efeito por fórmula de vantagem")
class VantagemEfeitoFormulaIntegrationTest extends ContratoMvcTestBase {

    private static final String EFEITOS = "/api/v1/jogos/{j}/configuracoes/vantagens/{v}/efeitos";

    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private ConfiguracaoAptidaoRepository aptidaoRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private MembroCorpoConfigRepository membroRepository;
    @Autowired private FichaAtributoRepository fichaAtributoRepository;
    @Autowired private FichaAptidaoRepository fichaAptidaoRepository;
    @Autowired private FichaBonusRepository fichaBonusRepository;
    @Autowired private FichaVidaRepository fichaVidaRepository;
    @Autowired private FichaVidaMembroRepository fichaVidaMembroRepository;
    @Autowired private FichaEssenciaRepository fichaEssenciaRepository;
    @Autowired private FichaAmeacaRepository fichaAmeacaRepository;

    @Test
    @DisplayName("'nivel_vantagem * 2' em Força, vantagem nível 3: Força +6, com o nome da vantagem na origem")
    void somaNoAtributo() throws Exception {
        VantagemConfig vantagem = vantagem("Braço de Ferro");
        Long forca = atributo("FOR").getId();
        efeito(vantagem, "nivel_vantagem * 2", "\"atributoAlvoId\":" + forca)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.atributoAlvoId").value(forca.intValue()));
        Long ficha = ficha();
        Map<String, Integer> antes = numeros(ficha);

        nivelTres(ficha, vantagem);

        Map<String, Integer> depois = numeros(ficha);
        assertThat(depois.get("atributo FOR outros") - antes.get("atributo FOR outros")).isEqualTo(6);
        assertThat(depois.get("atributo FOR total") - antes.get("atributo FOR total")).isEqualTo(6);
        String parcela = ("$.origens.atributos[?(@.configId == %d)].origens[?(@.nome == 'Braço de Ferro')]")
                .formatted(forca);
        como(mestre, get("/api/v1/fichas/{f}/resumo", ficha))
                .andExpect(jsonPath(parcela + ".valor").value(contains(6)))
                .andExpect(jsonPath(parcela + ".origem").value(contains("VANTAGEM")))
                .andExpect(jsonPath(parcela + ".formula").value(contains("nivel_vantagem * 2")));
    }

    @Test
    @DisplayName("Bônus usa os totais finais e o nível do personagem; atributos enxergam os valores de antes")
    void ordemDaConta() throws Exception {
        VantagemConfig vantagem = vantagem("Cruzada");
        AtributoConfig forca = atributo("FOR");
        AtributoConfig agilidade = atributo("AGI");
        BonusConfig bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        Long ficha = ficha();
        como(mestre, put("/api/v1/fichas/{f}/atributos", ficha).content(
                "[{\"atributoConfigId\":%d,\"base\":2},{\"atributoConfigId\":%d,\"base\":3}]"
                        .formatted(forca.getId(), agilidade.getId()))).andExpect(status().isOk());
        Map<String, Integer> antes = numeros(ficha);
        int forcaAntes = antes.get("atributo FOR total");
        int agilidadeAntes = antes.get("atributo AGI total");

        efeito(vantagem, "AGI + 1", "\"atributoAlvoId\":" + forca.getId()).andExpect(status().isCreated());
        efeito(vantagem, "for + 1", "\"atributoAlvoId\":" + agilidade.getId()).andExpect(status().isCreated());
        efeito(vantagem, "FOR * 100 + nivel_vantagem * 10 + nivel", "\"bonusAlvoId\":" + bonus.getId())
                .andExpect(status().isCreated());
        nivelTres(ficha, vantagem);

        Map<String, Integer> depois = numeros(ficha);
        int forcaFinal = forcaAntes + agilidadeAntes + 1;
        assertThat(depois.get("atributo FOR total")).isEqualTo(forcaFinal);
        assertThat(depois.get("atributo AGI total")).isEqualTo(agilidadeAntes + forcaAntes + 1);
        String chave = "bonus " + bonus.getNome() + " vantagens";
        assertThat(depois.get(chave) - antes.get(chave))
                .isEqualTo(forcaFinal * 100 + 30 + depois.get("nivel"));
    }

    @Test
    @DisplayName("Conta que falha vale zero e não derruba a ficha")
    void falhaValeZero() throws Exception {
        VantagemConfig vantagem = vantagem("Zerada");
        efeito(vantagem, "10 / (FOR - FOR)", "\"atributoAlvoId\":" + atributo("FOR").getId())
                .andExpect(status().isCreated());
        Long ficha = ficha();
        Map<String, Integer> antes = numeros(ficha);

        nivelTres(ficha, vantagem);

        assertThat(numeros(ficha)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Com alvo, fórmula errada ou dois alvos são recusados; sem alvo é só descrição")
    void validacaoAoSalvar() throws Exception {
        VantagemConfig vantagem = vantagem("Validada");
        String forca = "\"atributoAlvoId\":" + atributo("FOR").getId();
        BonusConfig bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);

        efeito(vantagem, "total * 2", forca)
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.message").value("Fórmula usa siglas que não existem: total"));
        efeito(vantagem, "nivel +", forca).andExpect(status().is4xxClientError());
        efeito(vantagem, "nivel", forca + ",\"bonusAlvoId\":" + bonus.getId())
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.message").value("Escolha onde a fórmula soma."));
        var outro = criarJogo(mestre, "Outro " + UUID.randomUUID());
        Long alheio = atributoRepository.findByJogoIdOrderByOrdemExibicao(outro.getId()).get(0).getId();
        efeito(vantagem, "nivel", "\"atributoAlvoId\":" + alheio).andExpect(status().isNotFound());
        efeito(vantagem, "total * 2", "\"descricaoEfeito\":\"só texto\"").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Ficha com todos os tipos de efeito e fórmula sem alvo muda exatamente o que já mudava")
    void semAlvoNadaMuda() throws Exception {
        VantagemConfig vantagem = vantagem("Tudo");
        AtributoConfig forca = atributo("FOR");
        AptidaoConfig aptidao = aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        BonusConfig bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        MembroCorpoConfig membro = membroRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        for (String corpo : new String[]{
                "\"tipoEfeito\":\"BONUS_ATRIBUTO\",\"valorPorNivel\":2,\"atributoAlvoId\":" + forca.getId(),
                "\"tipoEfeito\":\"BONUS_APTIDAO\",\"valorFixo\":4,\"aptidaoAlvoId\":" + aptidao.getId(),
                "\"tipoEfeito\":\"BONUS_DERIVADO\",\"valorFixo\":5,\"bonusAlvoId\":" + bonus.getId(),
                "\"tipoEfeito\":\"BONUS_VIDA\",\"valorPorNivel\":10",
                "\"tipoEfeito\":\"BONUS_ESSENCIA\",\"valorFixo\":7",
                "\"tipoEfeito\":\"BONUS_VIDA_MEMBRO\",\"valorFixo\":3,\"membroAlvoId\":" + membro.getId(),
                "\"tipoEfeito\":\"DADO_UP\"",
                "\"tipoEfeito\":\"FORMULA_CUSTOMIZADA\",\"formula\":\"nivel * 2\""}) {
            como(mestre, post(EFEITOS, jogo.getId(), vantagem.getId()).content("{" + corpo + "}"))
                    .andExpect(status().isCreated());
        }
        Long ficha = ficha();
        Map<String, Integer> antes = numeros(ficha);

        nivelTres(ficha, vantagem);

        Map<String, Integer> mudou = new TreeMap<>();
        numeros(ficha).forEach((chave, valor) -> {
            int diferenca = valor - antes.get(chave);
            if (diferenca != 0 && !chave.contains("impeto") && !chave.startsWith("bonus ")
                    && !chave.startsWith("membro ")) {
                mudou.put(chave, diferenca);
            }
        });
        Map<String, Integer> depois = numeros(ficha);
        assertThat(mudou).containsExactlyInAnyOrderEntriesOf(Map.of(
                "atributo FOR outros", 6, "atributo FOR total", 6,
                "aptidao " + aptidao.getNome() + " outros", 4, "aptidao " + aptidao.getNome() + " total", 4,
                "vida vt", 30, "vida total", 30,
                "essencia vantagens", 7, "essencia total", 7));
        String derivado = "bonus " + bonus.getNome() + " vantagens";
        assertThat(depois.get(derivado) - antes.get(derivado)).isEqualTo(5);
        depois.keySet().stream().filter(c -> c.startsWith("bonus ") && c.endsWith(" vantagens") && !c.equals(derivado))
                .forEach(c -> assertThat(depois.get(c)).isEqualTo(antes.get(c)));
        como(mestre, get("/api/v1/fichas/{f}/resumo", ficha))
                .andExpect(jsonPath("$.origens..origens[?(@.formula == 'nivel * 2')]").value(empty()));
    }

    @Test
    @DisplayName("O alvo conta como uso do atributo e vai na exportação, na importação e na duplicação")
    void alvoViajaEProtege() throws Exception {
        VantagemConfig vantagem = vantagem("Levada");
        AtributoConfig forca = atributo("FOR");
        efeito(vantagem, "nivel_vantagem", "\"atributoAlvoId\":" + forca.getId()).andExpect(status().isCreated());

        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", forca.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("Levada")));

        String arquivo = como(mestre, get("/api/v1/jogos/{j}/config/export", jogo.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var destino = criarJogo(mestre, "Destino " + UUID.randomUUID());
        como(mestre, post("/api/v1/jogos/{j}/config/import", destino.getId()).content(arquivo))
                .andExpect(status().is2xxSuccessful());
        conferirCopia(destino.getId());

        String copia = como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Copia %s\"}".formatted(UUID.randomUUID())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        conferirCopia(((Number) JsonPath.read(copia, "$.jogoId")).longValue());
    }

    @Test
    @DisplayName("Condição temporária continua sendo parcela à parte, e a fórmula de bônus lê o total com ela")
    void comCondicaoTemporaria() throws Exception {
        VantagemConfig vantagem = vantagem("Firme");
        AtributoConfig forca = atributo("FOR");
        BonusConfig bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        efeito(vantagem, "nivel_vantagem * 2", "\"atributoAlvoId\":" + forca.getId()).andExpect(status().isCreated());
        efeito(vantagem, "FOR * 100", "\"bonusAlvoId\":" + bonus.getId()).andExpect(status().isCreated());
        Long ficha = ficha();
        int forcaAntes = numeros(ficha).get("atributo FOR total");
        nivelTres(ficha, vantagem);
        Long condicao = criarEObterId("/api/v1/configuracoes/condicoes", ("{\"jogoId\":%d,\"nome\":\"Exausto BE57\","
                + "\"cor\":\"#000000\",\"duracaoTipo\":\"ATE_RETIRAR\",\"efeitos\":[{\"alvo\":\"ATRIBUTO\","
                + "\"alvoConfigId\":%d,\"valor\":-1}]}").formatted(jogo.getId(), forca.getId()));
        // condição só entra em personagem concluído
        entityManager.createNativeQuery("update fichas set status = 'COMPLETA' where id = " + ficha).executeUpdate();
        como(mestre, post("/api/v1/fichas/{f}/condicoes", ficha).content("{\"condicaoId\":" + condicao + "}"))
                .andExpect(status().isOk());

        Map<String, Integer> depois = numeros(ficha);
        assertThat(depois.get("atributo FOR total")).isEqualTo(forcaAntes + 6 - 1);
        assertThat(depois.get("atributo FOR outros")).isEqualTo(6);
        assertThat(depois.get("bonus " + bonus.getNome() + " vantagens")).isEqualTo((forcaAntes + 5) * 100);
        String parcelas = "$.origens.atributos[?(@.configId == %d)].origens[?(@.origem == 'CONDICAO')].valor"
                .formatted(forca.getId());
        como(mestre, get("/api/v1/fichas/{f}/resumo", ficha)).andExpect(jsonPath(parcelas).value(contains(-1)));
    }

    private void conferirCopia(Long jogoId) throws Exception {
        sincronizar();
        VantagemConfig copia = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(v -> v.getNome().equals("Levada")).findFirst().orElseThrow();
        AtributoConfig forca = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(a -> a.getAbreviacao().equals("FOR")).findFirst().orElseThrow();
        como(mestre, get(EFEITOS, jogoId, copia.getId()))
                .andExpect(jsonPath("$[0].atributoAlvoId").value(forca.getId().intValue()));
    }

    private ResultActions efeito(VantagemConfig vantagem, String formula, String resto) throws Exception {
        return como(mestre, post(EFEITOS, jogo.getId(), vantagem.getId())
                .content("{\"tipoEfeito\":\"FORMULA_CUSTOMIZADA\",\"formula\":\"%s\",%s}".formatted(formula, resto)));
    }

    private VantagemConfig vantagem(String nome) {
        VantagemConfig salva = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).nivelMaximo(5).formulaCusto("0").ordemExibicao(900).build());
        sincronizar();
        return salva;
    }

    private AtributoConfig atributo(String sigla) {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> a.getAbreviacao().equals(sigla)).findFirst().orElseThrow();
    }

    private Long ficha() throws Exception {
        return criarEObterId("/api/v1/jogos/{j}/npcs",
                "{\"jogoId\":%d,\"nome\":\"Aria\",\"semLimiteDePontos\":true}".formatted(jogo.getId()), jogo.getId());
    }

    private void nivelTres(Long ficha, VantagemConfig vantagem) throws Exception {
        Long linha = criarEObterId("/api/v1/fichas/{f}/vantagens",
                "{\"vantagemConfigId\":%d}".formatted(vantagem.getId()), ficha);
        for (int i = 0; i < 2; i++) {
            como(mestre, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, linha)).andExpect(status().isOk());
        }
    }

    /** Todos os números calculados gravados na ficha. */
    private Map<String, Integer> numeros(Long ficha) {
        sincronizar();
        Map<String, Integer> n = new TreeMap<>();
        fichaAtributoRepository.findByFichaId(ficha).forEach(a -> {
            String chave = "atributo " + a.getAtributoConfig().getAbreviacao();
            n.put(chave + " outros", a.getOutros());
            n.put(chave + " total", a.getTotal());
            n.put(chave + " impeto", (int) Math.round(a.getImpeto() * 100));
        });
        fichaAptidaoRepository.findByFichaId(ficha).forEach(a -> {
            String chave = "aptidao " + a.getAptidaoConfig().getNome();
            n.put(chave + " outros", a.getOutros());
            n.put(chave + " total", a.getTotal());
        });
        fichaBonusRepository.findByFichaId(ficha).forEach(b -> {
            String chave = "bonus " + b.getBonusConfig().getNome();
            n.put(chave + " vantagens", b.getVantagens());
            n.put(chave + " total", b.getTotal());
        });
        fichaVidaMembroRepository.findByFichaId(ficha)
                .forEach(m -> n.put("membro " + m.getMembroCorpoConfig().getNome(), m.getVida()));
        FichaVida vida = fichaVidaRepository.findByFichaId(ficha).orElseThrow();
        n.put("vida vt", vida.getVt());
        n.put("vida total", vida.getVidaTotal());
        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(ficha).orElseThrow();
        n.put("essencia vantagens", essencia.getVantagens());
        n.put("essencia total", essencia.getTotal());
        n.put("ameaca total", fichaAmeacaRepository.findByFichaId(ficha).orElseThrow().getTotal());
        n.put("nivel", jogoNivel(ficha));
        return n;
    }

    private int jogoNivel(Long ficha) {
        return entityManager.find(Ficha.class, ficha).getNivel();
    }
}
