package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CargaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FaixaCargaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.UsoConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Penalidade por excesso de peso")
class ExcessoDePesoIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaPreviewService previewService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private FichaItemService itemService;

    @Autowired
    private CargaService cargaService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaAjusteService ajusteService;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService recalculoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportService;
    @Autowired private UsoConfiguracaoService usoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private ItemConfigRepository itemConfigRepository;
    @Autowired private ItemConfigService itemConfigService;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Jogo jogo;
    private Long fichaId;
    private AtributoConfig forca;
    private AtributoConfig agilidade;
    private BigDecimal limite;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Peso " + id).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Carregador", null, null, null, null, null, null, false)).getId();
        forca = atributo("FOR");
        agilidade = atributo("AGI");
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        limite = cargaService.limite(fichaId);
        assertThat(limite).isPositive();
    }

    @Test
    @DisplayName("Jogo novo nasce com as duas faixas de Agilidade")
    void faixasPadrao() {
        assertThat(regrasService.faixasDeCarga(jogo.getId()))
                .extracting(FaixaCargaResponse::aPartirDe, f -> f.penalidades().getFirst().alvoNome(),
                        f -> f.penalidades().getFirst().valor())
                .containsExactly(tuple(100, agilidade.getNome(), 2), tuple(150, agilidade.getNome(), 5));
    }

    @Test
    @DisplayName("Exatamente o limite não penaliza; acima vale só a faixa mais alta e sai sozinha")
    void faixas() {
        int cheia = total(agilidade);

        Long noLimite = carregar(limite);
        assertThat(total(agilidade)).isEqualTo(cheia);
        assertThat(carga().faixa()).isNull();

        Long pouco = carregar(BigDecimal.ONE);
        assertThat(total(agilidade)).isEqualTo(cheia - 2);
        assertThat(carga().faixa().aPartirDe()).isEqualTo(100);
        assertThat(carga().aliviar()).isEqualByComparingTo(BigDecimal.ONE);

        Long muito = carregar(limite);
        assertThat(total(agilidade)).isEqualTo(cheia - 5);
        assertThat(carga().faixa().penalidades()).singleElement()
                .satisfies(p -> assertThat(p.valor()).isEqualTo(5));
        assertThat(vidaService.getEstadoCombate(fichaId).carga()).isEqualTo(carga());
        assertThat(origens(agilidade)).contains(tuple(TipoOrigem.CONDICAO, "Excesso de peso", -5));

        for (Long item : List.of(muito, pouco)) {
            itemService.removerItem(fichaId, item, mestre.getId());
            sincronizar();
        }
        assertThat(total(agilidade)).isEqualTo(cheia);
        itemService.removerItem(fichaId, noLimite, mestre.getId());
    }

    @Test
    @DisplayName("Penalidade em Força não baixa o limite, e o ajuste do Mestre em Força entra nele")
    void semLaco() {
        salvar(faixa(100, penalidade(AlvoEfeito.ATRIBUTO, forca.getId(), 8)));
        int cheia = total(forca);

        carregar(limite.add(BigDecimal.ONE));

        for (int i = 0; i < 3; i++) {
            fichaService.recalcularFicha(fichaId);
            sincronizar();
            assertThat(total(forca)).isEqualTo(cheia - 8);
            assertThat(carga().limite()).isEqualByComparingTo(limite);
            assertThat(cargaService.limite(fichaId)).isEqualByComparingTo(limite);
        }
        ajusteService.criar(fichaId, new FichaAjusteRequest(AlvoEfeito.ATRIBUTO, forca.getId(), 50, "Touro", null));
        sincronizar();
        assertThat(carga().limite()).isGreaterThan(limite);
        assertThat(carga().faixa()).isNull();
        assertThat(total(forca)).isEqualTo(cheia + 50);
    }

    @Test
    @DisplayName("Penalidade de vida não tira a vida atual nem ao restaurar")
    void penalidadeDeVida() {
        salvar(faixa(100, penalidade(AlvoEfeito.VIDA, null, 4)));
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", fichaId);
        sincronizar();
        int cheia = vidaService.getEstadoCombate(fichaId).vidaTotal();
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", cheia, fichaId);

        Long peso = carregar(limite.add(BigDecimal.ONE));
        assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(cheia - 4);
        vidaService.resetarEstado(fichaId);
        sincronizar();
        itemService.removerItem(fichaId, peso, mestre.getId());
        sincronizar();

        assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(cheia);
    }

    @Test
    @DisplayName("Cópia de ficha com excesso de peso nasce cheia e continua cheia sem o peso")
    void copiaComPesoNasceCheia() {
        salvar(faixa(100, penalidade(AlvoEfeito.VIDA, null, 4)));
        int cheia = vidaService.getEstadoCombate(fichaId).vidaTotal();
        carregar(limite.add(BigDecimal.ONE));
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", cheia - 2, fichaId);

        Long copia = fichaService.duplicar(fichaId, "Cópia", false).getId();
        sincronizar();
        salvar();
        fichaService.recalcularFicha(copia);
        sincronizar();

        assertThat(vidaService.getEstadoCombate(copia).vidaAtual()).isEqualTo(cheia);
    }

    @Test
    @DisplayName("Sem faixa não há penalidade; com Peso e carga desligada nada é calculado nem mostrado")
    void semFaixaEDesligada() {
        int cheia = total(agilidade);
        carregar(limite.multiply(BigDecimal.TEN));

        salvar();
        assertThat(total(agilidade)).isEqualTo(cheia);
        assertThat(carga().temFaixas()).isFalse();

        salvar(faixa(100, penalidade(AlvoEfeito.ATRIBUTO, agilidade.getId(), 2)));
        assertThat(total(agilidade)).isEqualTo(cheia - 2);
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                java.util.Map.of(ParteDoJogo.PESO_CARGA, false), null));
        sincronizar();
        assertThat(total(agilidade)).isEqualTo(cheia);
        assertThat(carga()).isNull();
        assertThat(vidaService.getEstadoCombate(fichaId).carga()).isNull();
    }

    @Test
    @DisplayName("Duas faixas no mesmo corte, alvo repetido e alvo de outro jogo são recusados")
    void recusas() {
        var penalidade = penalidade(AlvoEfeito.ATRIBUTO, agilidade.getId(), 1);
        assertThatThrownBy(() -> salvar(faixa(100, penalidade), faixa(100, penalidade)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> salvar(faixa(100, penalidade, penalidade)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> salvar(faixa(100, penalidade(AlvoEfeito.ATRIBUTO, -1L, 1))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Atributo de faixa está em uso; duplicar e exportar levam as faixas")
    void usoDuplicarExportar() {
        salvar(faixa(120, penalidade(AlvoEfeito.ATRIBUTO, agilidade.getId(), 3)));

        assertThatThrownBy(() -> usoService.exigirSemUso(atributoRepository.findById(agilidade.getId()).orElseThrow()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("faixas de peso");

        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();
        assertThat(regrasService.faixasDeCarga(copia)).singleElement().satisfies(f -> {
            assertThat(f.aPartirDe()).isEqualTo(120);
            assertThat(f.penalidades().getFirst().alvoConfigId()).isNotEqualTo(agilidade.getId());
            assertThat(f.penalidades().getFirst().alvoNome()).isEqualTo(agilidade.getNome());
        });

        var arquivo = exportService.exportar(jogo.getId());
        salvar();
        exportService.importar(jogo.getId(), new ConfigImportRequest(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), null, null, null, null, null, null, null, arquivo.regras()));
        sincronizar();
        assertThat(regrasService.faixasDeCarga(jogo.getId())).singleElement()
                .satisfies(f -> assertThat(f.penalidades().getFirst().alvoConfigId()).isEqualTo(agilidade.getId()));
    }

    @Test
    @DisplayName("Mudar o peso de um item do catálogo recalcula quem o carrega")
    void pesoDoCatalogo() {
        int cheia = total(agilidade);
        ItemConfig item = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        itemService.adicionarItem(fichaId, new FichaItemAdicionarRequest(item.getId(), 1, null, true), mestre.getId());
        sincronizar();
        assertThat(total(agilidade)).isEqualTo(cheia);

        ItemConfig pesado = itemConfigRepository.findById(item.getId()).orElseThrow();
        pesado.getRaridade().getNome();
        entityManager.detach(pesado);
        pesado.setPeso(limite.add(BigDecimal.ONE));
        itemConfigService.atualizar(item.getId(), pesado);
        sincronizar();

        assertThat(total(agilidade)).isEqualTo(cheia - 2);
    }

    @Test
    @DisplayName("Criar item no catálogo ou mudar só a descrição não recalcula as fichas")
    void catalogoSemMudancaDePeso() {
        ItemConfig modelo = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        marcar();

        itemConfigService.criar(ItemConfig.builder().jogo(modelo.getJogo()).nome("Corda nova")
                .raridade(modelo.getRaridade()).tipo(modelo.getTipo()).peso(BigDecimal.ONE).nivelMinimo(1).build());
        sincronizar();
        assertThat(marca()).isEqualTo(MARCA);

        ItemConfig editado = itemConfigRepository.findById(modelo.getId()).orElseThrow();
        editado.getRaridade().getNome();
        entityManager.detach(editado);
        editado.setDescricao("Outra descrição");
        itemConfigService.atualizar(modelo.getId(), editado);
        sincronizar();
        assertThat(marca()).isEqualTo(MARCA);
    }

    @Test
    @DisplayName("Dar item a ficha morta, ou com Peso e carga desligada, não recalcula")
    void itemSemEfeitoDePeso() {
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        marcar();
        carregar(BigDecimal.ONE);
        assertThat(marca()).isEqualTo(MARCA);

        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", fichaId);
        sincronizar();
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                java.util.Map.of(ParteDoJogo.PESO_CARGA, false), null));
        marcar();
        carregar(BigDecimal.ONE);
        assertThat(marca()).isEqualTo(MARCA);
    }

    @Test
    @DisplayName("Arquivo com penalidade sem alvo é recusado com mensagem")
    void importarSemAlvo() {
        var regras = new ConfigExportResponse.RegrasExport(List.of(), null, List.of(
                new ConfigExportResponse.FaixaCargaExport(100, List.of(
                        new ConfigExportResponse.PenalidadeCargaExport(null, "Agilidade", 2)))));

        assertThatThrownBy(() -> exportService.importar(jogo.getId(), new ConfigImportRequest(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), null, null, null, null, null, null, null, regras)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("sem alvo");
    }

    @Test
    @DisplayName("Fórmula de item que soma em Força sobe o limite na conta, na prévia, nas origens e na tela")
    void formulaDeItemSobeOLimite() {
        int cheia = total(agilidade);
        carregar(limite.add(BigDecimal.ONE));
        assertThat(total(agilidade)).isEqualTo(cheia - 2);

        equiparComFormula(forca, "nivel * 50");

        for (int i = 0; i < 2; i++) {
            assertThat(carga().limite()).isGreaterThan(limite.add(BigDecimal.ONE));
            assertThat(carga().faixa()).isNull();
            assertThat(total(agilidade)).isEqualTo(cheia);
            assertThat(previa(agilidade).total()).isEqualTo(cheia);
            assertThat(previa(agilidade).origens()).noneMatch(o -> CargaService.ORIGEM.equals(o.nome()));
            assertThat(origens(agilidade)).noneMatch(o -> o.toList().contains(CargaService.ORIGEM));
            fichaService.recalcularFicha(fichaId);
            sincronizar();
        }
    }

    @Test
    @DisplayName("Fórmula de item que tira Força baixa o limite, e o excesso passa a valer em tudo")
    void formulaDeItemBaixaOLimite() {
        int cheia = total(agilidade);
        carregar(limite);
        assertThat(total(agilidade)).isEqualTo(cheia);

        equiparComFormula(forca, "0 - 5");

        for (int i = 0; i < 2; i++) {
            assertThat(carga().limite()).isLessThan(limite);
            assertThat(carga().faixa()).isNotNull();
            int penalidade = carga().faixa().penalidades().getFirst().valor();
            assertThat(total(agilidade)).isEqualTo(cheia - penalidade);
            assertThat(previa(agilidade).total()).isEqualTo(cheia - penalidade);
            assertThat(previa(agilidade).origens())
                    .anyMatch(o -> CargaService.ORIGEM.equals(o.nome()) && o.valor() == -penalidade);
            assertThat(origens(agilidade))
                    .contains(tuple(TipoOrigem.CONDICAO, CargaService.ORIGEM, -penalidade));
            fichaService.recalcularFicha(fichaId);
            sincronizar();
        }
    }

    @Test
    @DisplayName("Fórmula de atributo usa o total de antes da penalidade de peso")
    void formulaDeAtributoAntesDaPenalidade() {
        int forcaCheia = total(forca);
        int agiCheia = total(agilidade);
        carregar(limite.multiply(BigDecimal.TEN));
        assertThat(total(agilidade)).isEqualTo(agiCheia - 5);

        equiparComFormula(forca, "agi");

        for (int i = 0; i < 2; i++) {
            assertThat(total(forca)).isEqualTo(forcaCheia + agiCheia);
            assertThat(total(agilidade)).isEqualTo(agiCheia - 5);
            fichaService.recalcularFicha(fichaId);
            sincronizar();
        }
    }

    @Test
    @DisplayName("Força tirada pela faixa não tira a vida nem a essência que vinham da fórmula do item")
    void penalidadeQueChegaPelaFormulaNaoTiraOAtual() {
        prepararVidaEEssenciaPelaForca();
        salvar(faixa(100, penalidade(AlvoEfeito.ATRIBUTO, forca.getId(), 3)));
        Long peso = carregar(limite.add(BigDecimal.ONE));
        conferirEstado(37, 37, 22, 22);
        recalcularDuasVezesEmMassa();
        conferirEstado(37, 37, 22, 22);

        itemService.removerItem(fichaId, peso, mestre.getId());
        sincronizar();
        conferirEstado(43, 43, 28, 28);
    }

    @Test
    @DisplayName("Ajuste do Mestre, sozinho e junto da faixa, também não tira o atual que vem da fórmula")
    void ajusteNoAtributoDaFormulaNaoTiraOAtual() {
        prepararVidaEEssenciaPelaForca();
        Long ajuste = ajustar(forca, -3);
        conferirEstado(37, 37, 22, 22);

        salvar(faixa(100, penalidade(AlvoEfeito.ATRIBUTO, forca.getId(), 2)));
        carregar(limite.add(BigDecimal.ONE));
        conferirEstado(33, 33, 18, 18);
        recalcularDuasVezesEmMassa();

        salvar();
        ajusteService.retirar(fichaId, ajuste);
        sincronizar();
        conferirEstado(43, 43, 28, 28);
    }

    @Test
    @DisplayName("Penalidade que chega à vida pela fórmula em Vigor não tira o atual")
    void formulaEmVigorNaoTiraOAtual() {
        equiparComFormula(atributo("VIG"), "for");
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", fichaId);
        sincronizar();
        vidaService.resetarEstado(fichaId);
        sincronizar();
        var cheio = vidaService.getEstadoCombate(fichaId);

        Long ajuste = ajustar(forca, -4);
        assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(cheio.vidaTotal() - 4);
        ajusteService.retirar(fichaId, ajuste);
        sincronizar();

        assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(cheio.vidaAtual());
        assertThat(vidaService.getEstadoCombate(fichaId).essenciaAtual()).isEqualTo(cheio.essenciaAtual());
    }

    @Test
    @DisplayName("Quem estava ferido volta como estava: tirar a penalidade não cura")
    void penalidadePelaFormulaNaoCura() {
        prepararVidaEEssenciaPelaForca();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 40 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 10 WHERE ficha_id = ?", fichaId);
        sincronizar();

        Long ajuste = ajustar(forca, -3);
        // Durante a penalidade a leitura corta no total
        conferirEstado(37, 37, 22, 10);
        ajusteService.retirar(fichaId, ajuste);
        sincronizar();
        conferirEstado(43, 40, 28, 10);
    }

    /** Vida 43 (com os 15 iniciais) e essência 28, sendo 20 da fórmula "for * 2" de um item. */
    private void prepararVidaEEssenciaPelaForca() {
        jdbc.update("UPDATE ficha_atributos SET base = 7 WHERE ficha_id = ? AND atributo_config_id IN (?, ?)",
                fichaId, atributo("VIG").getId(), atributo("SAB").getId());
        equiparComFormula(null, AlvoEfeito.VIDA, "for * 2");
        equiparComFormula(null, AlvoEfeito.ESSENCIA, "for * 2");
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", fichaId);
        sincronizar();
        vidaService.resetarEstado(fichaId);
        sincronizar();
        conferirEstado(43, 43, 28, 28);
    }

    private void conferirEstado(int vidaTotal, int vidaAtual, int essenciaTotal, int essenciaAtual) {
        var estado = vidaService.getEstadoCombate(fichaId);
        assertThat(List.of(estado.vidaTotal(), estado.vidaAtual(), estado.essenciaTotal(), estado.essenciaAtual()))
                .containsExactly(vidaTotal, vidaAtual, essenciaTotal, essenciaAtual);
    }

    private void recalcularDuasVezesEmMassa() {
        for (int i = 0; i < 2; i++) {
            recalculoService.recalcular(jogo.getId());
            sincronizar();
        }
    }

    @Test
    @DisplayName("Item de carga máxima soma só equipado, leva a penalidade junto e para em 1 kg")
    void cargaDeItem() {
        int cheia = total(agilidade);
        Long anel = equiparCarga(20);
        assertThat(carga().limite()).isEqualByComparingTo(limite.add(BigDecimal.valueOf(20)));

        carregar(limite.add(BigDecimal.ONE));
        assertThat(total(agilidade)).isEqualTo(cheia);

        itemService.desequiparItem(fichaId, anel, mestre.getId());
        sincronizar();
        assertThat(carga().limite()).isEqualByComparingTo(limite);
        assertThat(total(agilidade)).isEqualTo(cheia - 2);

        itemService.equiparItem(fichaId, anel, mestre.getId());
        sincronizar();
        assertThat(total(agilidade)).isEqualTo(cheia);

        equiparCarga(-10_000);
        assertThat(carga().limite()).isEqualByComparingTo(BigDecimal.ONE);

        jdbc.update("UPDATE atributo_config SET formula_impeto = '0' WHERE id = ?", forca.getId());
        entityManager.clear();
        assertThat(cargaService.limite(fichaId)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private Long equiparCarga(int quilos) {
        ItemConfig modelo = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        ItemConfig config = ItemConfig.builder().jogo(modelo.getJogo()).nome("Alça " + quilos)
                .raridade(modelo.getRaridade()).tipo(modelo.getTipo()).peso(BigDecimal.ZERO).nivelMinimo(1)
                .ordemExibicao(90).build();
        entityManager.persist(config);
        entityManager.persist(ItemEfeito.builder().itemConfig(config)
                .tipoEfeito(TipoItemEfeito.BONUS_CARGA).valorFixo(quilos).build());
        sincronizar();
        Long item = itemService.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(config.getId(), 1, null, true), mestre.getId()).getId();
        sincronizar();
        itemService.equiparItem(fichaId, item, mestre.getId());
        sincronizar();
        return item;
    }

    private Long ajustar(AtributoConfig alvo, int valor) {
        Long id = ajusteService.criar(fichaId,
                new FichaAjusteRequest(AlvoEfeito.ATRIBUTO, alvo.getId(), valor, "x", null)).id();
        sincronizar();
        return id;
    }

    private void equiparComFormula(AtributoConfig alvo, String formula) {
        equiparComFormula(alvo, null, formula);
    }

    private void equiparComFormula(AtributoConfig alvo, AlvoEfeito alvoFormula, String formula) {
        ItemConfig modelo = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        ItemConfig config = ItemConfig.builder().jogo(modelo.getJogo()).nome("Cinto " + alvoFormula + formula)
                .raridade(modelo.getRaridade()).tipo(modelo.getTipo()).peso(BigDecimal.ZERO).nivelMinimo(1)
                .ordemExibicao(90).build();
        entityManager.persist(config);
        entityManager.persist(ItemEfeito.builder().itemConfig(config)
                .tipoEfeito(TipoItemEfeito.FORMULA_CUSTOMIZADA).formula(formula)
                .atributoAlvo(alvo == null ? null : entityManager.find(AtributoConfig.class, alvo.getId()))
                .alvoFormula(alvoFormula).build());
        sincronizar();
        Long item = itemService.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(config.getId(), 1, null, true), mestre.getId()).getId();
        sincronizar();
        itemService.equiparItem(fichaId, item, mestre.getId());
        sincronizar();
    }

    private FichaPreviewResponse.AtributoPreview previa(AtributoConfig atributo) {
        FichaPreviewResponse resposta = previewService.simular(fichaId, new FichaPreviewRequest(null, null, null));
        entityManager.clear();
        return resposta.atributos().stream()
                .filter(a -> a.atributoConfigId().equals(atributo.getId()))
                .findFirst().orElseThrow();
    }

    /** Um total impossível: só um recálculo o desfaz. */
    private static final int MARCA = 7777;

    private void marcar() {
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_total = ? WHERE ficha_id = ?", MARCA, fichaId);
        entityManager.clear();
    }

    private int marca() {
        return jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private static FaixasCargaRequest.Faixa faixa(int corte, FaixasCargaRequest.Penalidade... penalidades) {
        return new FaixasCargaRequest.Faixa(corte, List.of(penalidades));
    }

    private static FaixasCargaRequest.Penalidade penalidade(AlvoEfeito alvo, Long id, int valor) {
        return new FaixasCargaRequest.Penalidade(alvo, id, valor);
    }

    private void salvar(FaixasCargaRequest.Faixa... faixas) {
        regrasService.salvarFaixasDeCarga(jogo.getId(), new FaixasCargaRequest(List.of(faixas)));
        sincronizar();
    }

    private Long carregar(BigDecimal peso) {
        Long raridade = raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
        Long id = itemService.adicionarItemCustomizado(fichaId,
                new FichaItemCustomizadoRequest("Pedra", raridade, peso, 1, null), mestre.getId()).getId();
        sincronizar();
        return id;
    }

    private CargaResponse carga() {
        return itemService.carga(fichaId);
    }

    private AtributoConfig atributo(String sigla) {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> sigla.equals(a.getAbreviacao())).findFirst().orElseThrow();
    }

    private int total(AtributoConfig atributo) {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, atributo.getId());
    }

    private List<org.assertj.core.groups.Tuple> origens(AtributoConfig atributo) {
        return resumoService.getResumoComOrigens(fichaId).origens().atributos().stream()
                .filter(n -> n.nome().equals(atributo.getNome()))
                .flatMap(n -> n.origens().stream())
                .map(o -> tuple(o.origem(), o.nome(), o.valor()))
                .toList();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
