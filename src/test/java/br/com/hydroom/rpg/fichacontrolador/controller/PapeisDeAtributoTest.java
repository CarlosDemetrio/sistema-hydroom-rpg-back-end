package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FaixasCargaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-59: atributos de vida, essência e carga escolhidos pelo Mestre")
class PapeisDeAtributoTest extends ContratoMvcTestBase {

    private static final String REGRAS = "/api/v1/jogos/{id}/regras";

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private FichaCondicaoService condicaoService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private CargaService cargaService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportService;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private ItemConfigRepository itemConfigRepository;
    @Autowired private JdbcTemplate jdbc;

    /** Retrato tirado do código de antes dos papéis: VIG 14 = 14 base + 3 item - 2 condição - 1 peso. */
    private static final String HOJE = "FOR:10 AGI:30 VIG:14 SAB:12 INTU:5 INT:10 AST:10 | vida 32 | essencia 14 "
            + "| carga 80 | vida[Nível=1; Couraça=6; Vigor=14 {VIG {VIG=14}}; Excesso de peso=-4; Vida inicial=15] "
            + "essencia[Nível=1; (Vigor + Sabedoria) / 2=13 {(VIG + SAB) / 2 {SAB=12, VIG=14}}]";

    private Long fichaId;

    @BeforeEach
    void montarFichaCheia() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Cheia", null, null, null, null, null, null, false)).getId();
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", fichaId);
        base("VIG", 14);
        base("SAB", 8);
        base("AGI", 30);
        base("INTU", 5);

        vantagem();
        itemEquipado();
        condicao();
        excessoDePeso();
        fichaService.recalcularFicha(fichaId);
        sincronizar();
    }

    @Test
    @DisplayName("Sem escolha, a ficha cheia dá os mesmos números de antes")
    void semEscolhaContaComoHoje() {
        assertThat(retrato()).isEqualTo(HOJE);

        regrasService.atualizar(jogo.getId(), new br.com.hydroom.rpg.fichacontrolador.dto.request
                .AtualizarRegrasJogoRequest(java.util.Map.of(ParteDoJogo.AMEACA, false), null));
        sincronizar();
        assertThat(retrato()).isEqualTo(HOJE);
    }

    @Test
    @DisplayName("GET devolve o atributo efetivo; sem a sigla e sem escolha, nulo")
    void idsEfetivos() throws Exception {
        como(mestre, get(REGRAS, jogo.getId()))
                .andExpect(jsonPath("$.atributoVidaId").value(id("VIG")))
                .andExpect(jsonPath("$.atributoEssenciaId").value(id("SAB")))
                .andExpect(jsonPath("$.atributoCargaId").value(id("FOR")));
        como(mestre, get("/api/v1/jogos/{id}/pacote-regras", jogo.getId()))
                .andExpect(jsonPath("$.atributoVidaId").value(id("VIG")))
                .andExpect(jsonPath("$.atributoEssenciaId").value(id("SAB")))
                .andExpect(jsonPath("$.atributoCargaId").value(id("FOR")));

        renomear("VIG", "CON");
        como(mestre, get(REGRAS, jogo.getId()))
                .andExpect(jsonPath("$.atributoVidaId").doesNotExist());
    }

    @Test
    @DisplayName("Trocar a vida recalcula as fichas e a origem leva o nome do atributo")
    void trocarVida() throws Exception {
        int vida = vida();
        int essencia = essencia();
        int vig = total("VIG");
        int sab = total("SAB");
        int agi = total("AGI");

        escolher("atributoVidaId", id("AGI"))
                .andExpect(header().string("X-Fichas-Recalculadas", "1"))
                .andExpect(jsonPath("$.atributoVidaId").value(id("AGI")));
        sincronizar();

        assertThat(vida()).isEqualTo(vida - vig + agi);
        // O atributo de vida também é metade da essência
        assertThat(essencia()).isEqualTo(essencia - (vig + sab) / 2 + (agi + sab) / 2);
        assertThat(origens()).contains("Agilidade=" + agi).doesNotContain("Vigor");
        assertThat(resumoService.getResumo(fichaId).vidaTotal()).isEqualTo(vida());
    }

    @Test
    @DisplayName("Essência e carga seguem o escolhido, inclusive o mesmo atributo da vida")
    void trocarEssenciaECarga() throws Exception {
        int essencia = essencia();
        int vig = total("VIG");
        int sab = total("SAB");

        escolher("atributoEssenciaId", id("VIG")).andExpect(status().isOk());
        sincronizar();
        assertThat(essencia()).isEqualTo(essencia - (vig + sab) / 2 + vig);
        assertThat(origens()).contains("(Vigor + Vigor) / 2");

        BigDecimal limite = cargaService.limite(fichaId);
        escolher("atributoCargaId", id("AGI")).andExpect(status().isOk());
        sincronizar();
        atributoRepository.findById(id("AGI")).orElseThrow().setFormulaImpeto("total * 2");
        sincronizar();
        assertThat(cargaService.limite(fichaId)).isNotEqualByComparingTo(limite).isPositive();
        assertThat(cargaService.limite(fichaId).intValue() % 2).isZero();
    }

    @Test
    @DisplayName("Jogo sem VIG com papel escolhido tem vida")
    void semVigComPapel() throws Exception {
        int vida = vida();
        int vig = total("VIG");
        renomear("VIG", "CON");
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        assertThat(vida()).isEqualTo(vida - vig);

        escolher("atributoVidaId", idDe("Vigor")).andExpect(status().isOk());
        sincronizar();
        assertThat(vida()).isEqualTo(vida);
    }

    @Test
    @DisplayName("Mandar o efetivo não recalcula, mas fixa a escolha; ficha morta não muda")
    void efetivoEFichaMorta() throws Exception {
        escolher("atributoVidaId", id("VIG"))
                .andExpect(header().doesNotExist("X-Fichas-Recalculadas"));
        int vida = vida();
        renomear("VIG", "CON");
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        assertThat(vida()).isEqualTo(vida);

        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        escolher("atributoVidaId", id("AGI")).andExpect(header().string("X-Fichas-Recalculadas", "0"));
        sincronizar();
        assertThat(vida()).isEqualTo(vida);
    }

    @Test
    @DisplayName("Atributo de outro jogo, excluído ou inexistente é recusado; jogador não troca")
    void recusas() throws Exception {
        Jogo outro = criarJogo(mestre, "Outro " + UUID.randomUUID());
        Long deFora = atributoRepository.findByJogoIdOrderByOrdemExibicao(outro.getId()).getFirst().getId();
        Long excluido = novoAtributo("Casco", "CAS");
        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", excluido)).andExpect(status().isNoContent());

        for (String campo : List.of("atributoVidaId", "atributoEssenciaId", "atributoCargaId")) {
            for (Long invalido : List.of(deFora, excluido, -1L)) {
                escolher(campo, invalido).andExpect(status().isUnprocessableEntity());
            }
        }
        como(jogador, put(REGRAS, jogo.getId()).content("{\"atributoVidaId\":" + id("AGI") + "}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Atributo com papel escolhido não é excluído")
    void papelNaoSeExclui() throws Exception {
        Long casco = novoAtributo("Casco", "CAS");
        for (String campo : List.of("atributoVidaId", "atributoEssenciaId", "atributoCargaId")) {
            escolher(campo, casco).andExpect(status().isOk());
            como(mestre, delete("/api/v1/configuracoes/atributos/{id}", casco))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Regras do jogo")));
            escolher(campo, id("AGI")).andExpect(status().isOk());
        }
        como(mestre, delete("/api/v1/configuracoes/atributos/{id}", casco)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Duplicar e exportar/importar levam o papel pela abreviação")
    void duplicarEExportar() throws Exception {
        escolher("atributoVidaId", id("AGI"));
        escolher("atributoCargaId", id("INTU"));
        sincronizar();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();
        conferirPapeis(copia, "AGI", "SAB", "INTU");

        autenticarMestre();
        var arquivo = exportService.exportar(jogo.getId());
        Jogo destino = criarJogo(mestre, "Destino " + UUID.randomUUID());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        exportService.importar(destino.getId(), new ConfigImportRequest(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), null, null, null, null, null, null, null, arquivo.regras()));
        sincronizar();
        conferirPapeis(destino.getId(), "AGI", "SAB", "INTU");
    }

    private void conferirPapeis(Long jogoId, String vida, String essencia, String carga) throws Exception {
        como(mestre, get(REGRAS, jogoId))
                .andExpect(jsonPath("$.atributoVidaId").value(id(jogoId, vida)))
                .andExpect(jsonPath("$.atributoEssenciaId").value(id(jogoId, essencia)))
                .andExpect(jsonPath("$.atributoCargaId").value(id(jogoId, carga)));
    }

    private org.springframework.test.web.servlet.ResultActions escolher(String campo, Long atributoId)
            throws Exception {
        return como(mestre, put(REGRAS, jogo.getId()).content("{\"" + campo + "\":" + atributoId + "}"));
    }

    private void vantagem() {
        Jogo doJogo = entityManager.find(Jogo.class, jogo.getId());
        VantagemConfig config = VantagemConfig.builder().jogo(doJogo).nome("Couraça")
                .nivelMaximo(5).formulaCusto("nivel").build();
        entityManager.persist(config);
        entityManager.persist(VantagemEfeito.builder().vantagemConfig(config)
                .tipoEfeito(TipoEfeito.BONUS_VIDA).valorPorNivel(BigDecimal.valueOf(2)).build());
        entityManager.persist(VantagemEfeito.builder().vantagemConfig(config)
                .tipoEfeito(TipoEfeito.BONUS_ATRIBUTO).atributoAlvo(atributo("SAB"))
                .valorFixo(BigDecimal.valueOf(4)).build());
        entityManager.persist(FichaVantagem.builder().ficha(entityManager.find(Ficha.class, fichaId))
                .vantagemConfig(config).nivelAtual(3).custoPago(0).build());
        sincronizar();
    }

    private void itemEquipado() {
        ItemConfig modelo = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        ItemConfig config = ItemConfig.builder().jogo(modelo.getJogo()).nome("Cinto de teste")
                .raridade(modelo.getRaridade()).tipo(modelo.getTipo()).peso(BigDecimal.ZERO).nivelMinimo(1)
                .ordemExibicao(90).build();
        entityManager.persist(config);
        entityManager.persist(ItemEfeito.builder().itemConfig(config)
                .tipoEfeito(TipoItemEfeito.BONUS_ATRIBUTO).atributoAlvo(atributo("VIG")).valorFixo(3).build());
        sincronizar();
        Long item = itemService.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(config.getId(), 1, null, true), mestre.getId()).getId();
        sincronizar();
        itemService.equiparItem(fichaId, item, mestre.getId());
        sincronizar();
    }

    private void condicao() {
        CondicaoConfig veneno = CondicaoConfig.builder().jogo(entityManager.find(Jogo.class, jogo.getId()))
                .nome("Veneno de teste").cor("#00aa00").duracaoTipo(DuracaoCondicao.ATE_RETIRAR).acumula(false)
                .jogadorPodeAplicar(false).ordemExibicao(90)
                .efeitos(new java.util.ArrayList<>(List.of(
                        new EfeitoAlvo(AlvoEfeito.ATRIBUTO, id("VIG"), -2))))
                .build();
        entityManager.persist(veneno);
        sincronizar();
        condicaoService.aplicar(fichaId, new AplicarCondicaoRequest(veneno.getId(), null, null));
        sincronizar();
    }

    private void excessoDePeso() {
        regrasService.salvarFaixasDeCarga(jogo.getId(), new FaixasCargaRequest(List.of(
                new FaixasCargaRequest.Faixa(100, List.of(
                        new FaixasCargaRequest.Penalidade(AlvoEfeito.ATRIBUTO, id("VIG"), 1),
                        new FaixasCargaRequest.Penalidade(AlvoEfeito.VIDA, null, 4))))));
        sincronizar();
        Long raridade = raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        itemService.adicionarItemCustomizado(fichaId, new FichaItemCustomizadoRequest("Bigorna", raridade,
                cargaService.limite(fichaId).add(BigDecimal.ONE), 1, null), mestre.getId());
        sincronizar();
    }

    /** Tudo o que os três papéis mexem, lido do banco. */
    private String retrato() {
        String atributos = jdbc.queryForList(
                        "SELECT c.abreviacao || ':' || f.total FROM ficha_atributos f "
                                + "JOIN atributo_config c ON c.id = f.atributo_config_id "
                                + "WHERE f.ficha_id = ? ORDER BY c.ordem_exibicao", String.class, fichaId)
                .stream().collect(Collectors.joining(" "));
        return atributos + " | vida " + vida() + " | essencia " + essencia()
                + " | carga " + cargaService.limite(fichaId).stripTrailingZeros().toPlainString()
                + " | " + origens();
    }

    private void autenticarMestre() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
    }

    private String origens() {
        autenticarMestre();
        var origens = resumoService.getResumoComOrigens(fichaId).origens();
        sincronizar();
        return "vida[" + texto(origens.vida().origens()) + "] essencia[" + texto(origens.essencia().origens()) + "]";
    }

    private static String texto(List<br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse> parcelas) {
        return parcelas.stream()
                .map(o -> o.nome() + "=" + o.valor()
                        + (o.formula() == null ? "" : " {" + o.formula() + " "
                        + new java.util.TreeMap<>(o.atributos()) + "}"))
                .collect(Collectors.joining("; "));
    }

    private int vida() {
        return jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private int essencia() {
        return jdbc.queryForObject("SELECT total FROM ficha_essencia WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private int total(String sigla) {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, id(sigla));
    }

    private void base(String sigla, int valor) {
        jdbc.update("UPDATE ficha_atributos SET base = ? WHERE ficha_id = ? AND atributo_config_id = ?",
                valor, fichaId, id(sigla));
    }

    private void renomear(String de, String para) {
        jdbc.update("UPDATE atributo_config SET abreviacao = ? WHERE id = ?", para, id(de));
        entityManager.clear();
    }

    private Long novoAtributo(String nome, String sigla) {
        AtributoConfig novo = AtributoConfig.builder().jogo(entityManager.find(Jogo.class, jogo.getId()))
                .nome(nome).abreviacao(sigla).ordemExibicao(99).build();
        entityManager.persist(novo);
        sincronizar();
        return novo.getId();
    }

    private AtributoConfig atributo(String sigla) {
        return entityManager.find(AtributoConfig.class, id(sigla));
    }

    private Long id(String sigla) {
        return id(jogo.getId(), sigla);
    }

    private Long id(Long jogoId, String sigla) {
        return jdbc.queryForObject(
                "SELECT id FROM atributo_config WHERE jogo_id = ? AND abreviacao = ?", Long.class, jogoId, sigla);
    }

    private Long idDe(String nome) {
        return jdbc.queryForObject(
                "SELECT id FROM atributo_config WHERE jogo_id = ? AND nome = ?", Long.class, jogo.getId(), nome);
    }
}
