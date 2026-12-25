package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.DadoVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Efeitos de item na ficha")
class FichaItemEfeitoIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaItemDetalhes detalhes;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private FichaItemEfeitoService efeitos;
    @Autowired private FichaResumoService resumo;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;
    private RaridadeItemConfig raridade;
    private TipoItemConfig tipo;
    private AtributoConfig forca;
    private AtributoConfig agilidade;
    private BonusConfig bba;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder().nome("Mestre").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Efeito " + id).build());
        jogador = usuarioRepository.save(Usuario.builder().nome("Jogador").email("j" + id + "@test.com")
                .provider("google").providerId("j" + id).role("JOGADOR").build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, null, null, null, null, false)).getId();
        raridade = RaridadeItemConfig.builder().jogo(jogo).nome("Raridade de efeito").cor("#999999")
                .ordemExibicao(90).podeJogadorAdicionar(true).build();
        entityManager.persist(raridade);
        tipo = TipoItemConfig.builder().jogo(jogo).nome("Tipo de efeito").categoria(CategoriaItem.ACESSORIO)
                .requerDuasMaos(false).ordemExibicao(90).build();
        entityManager.persist(tipo);
        forca = porSigla("FOR");
        agilidade = porSigla("AGI");
        bba = entityManager.createQuery("select b from BonusConfig b where b.jogo.id = :j and b.nome = 'B.B.A'",
                BonusConfig.class).setParameter("j", jogo.getId()).getSingleResult();
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        recalcular();
    }

    @Test
    @DisplayName("Fórmula soma em bônus e vida; fórmulas de atributo cruzadas usam o valor de antes")
    void formulas() {
        int bbaAntes = bonus(bba);
        int vidaAntes = vida();
        int forcaAntes = total(forca);
        int agiAntes = total(agilidade);

        Long anel = equipar(config("Anel", formula("nivel * 2", e -> e.bonusAlvo(bba)),
                formula("for", e -> e.alvoFormula(AlvoEfeito.VIDA))));
        int nivel = jdbc.queryForObject("SELECT nivel FROM fichas WHERE id = ?", Integer.class, fichaId);
        assertThat(bonus(bba)).isEqualTo(bbaAntes + nivel * 2);
        assertThat(vida()).isEqualTo(vidaAntes + forcaAntes);
        itemService.desequiparItem(fichaId, anel, mestre.getId());
        sincronizar();

        // FOR += AGI e AGI += FOR: cada uma enxerga o total de antes, em qualquer ordem
        Long um = equipar(config("Faixa", formula("agi", e -> e.atributoAlvo(forca))));
        Long dois = equipar(config("Bota", formula("for", e -> e.atributoAlvo(agilidade))));
        assertThat(total(forca)).isEqualTo(forcaAntes + agiAntes);
        assertThat(total(agilidade)).isEqualTo(agiAntes + forcaAntes);

        for (Long item : List.of(um, dois)) {
            itemService.desequiparItem(fichaId, item, mestre.getId());
        }
        sincronizar();
        equipar(dois);
        equipar(um);
        assertThat(total(forca)).isEqualTo(forcaAntes + agiAntes);
        assertThat(total(agilidade)).isEqualTo(agiAntes + forcaAntes);
        recalcular();
        recalcular();
        assertThat(total(forca)).isEqualTo(forcaAntes + agiAntes);
    }

    @Test
    @DisplayName("Subir de nível refaz a fórmula")
    void nivelRefaz() {
        int antes = bonus(bba);
        equipar(config("Anel", formula("nivel * 3", e -> e.bonusAlvo(bba))));
        jdbc.update("UPDATE fichas SET nivel = 5 WHERE id = ?", fichaId);
        recalcular();
        assertThat(bonus(bba)).isEqualTo(antes + 15);
    }

    @Test
    @DisplayName("Fórmula incompleta ou com sigla velha não soma nem derruba a ficha")
    void formulaAntiga() {
        int bbaAntes = bonus(bba);
        equipar(config("Velho", formula("total + base", e -> e.bonusAlvo(bba)), formula("nivel", e -> e),
                ItemEfeito.builder().tipoEfeito(TipoItemEfeito.EFEITO_DADO)));

        assertThat(bonus(bba)).isEqualTo(bbaAntes);
        assertThat(vidaService.getEstadoCombate(fichaId).dados()).isEmpty();
    }

    @Test
    @DisplayName("Dado aparece na sessão e no item só quando equipado e inteiro")
    void dado() {
        ItemConfig cajado = config("Cajado", ItemEfeito.builder().tipoEfeito(TipoItemEfeito.EFEITO_DADO)
                .dadoNome("Fogo").dadoFaces(6).dadoQuantidade(2),
                ItemEfeito.builder().tipoEfeito(TipoItemEfeito.EFEITO_DADO).dadoFaces(8).dadoQuantidade(1));
        Long item = adicionar(cajado);
        assertThat(vidaService.getEstadoCombate(fichaId).dados()).isEmpty();
        assertThat(resposta(item).dados()).isEmpty();
        assertThat(resposta(item).efeitos()).containsExactlyInAnyOrder("Dado: 2D6 Fogo", "Dado: 1D8");
        assertThat(resposta(item).categoria()).isEqualTo(CategoriaItem.ACESSORIO);
        assertThat(resposta(item).consumivel()).isFalse();

        equipar(item);
        assertThat(vidaService.getEstadoCombate(fichaId).dados())
                .extracting(DadoVantagemResponse::nome, DadoVantagemResponse::dado,
                        DadoVantagemResponse::origem, DadoVantagemResponse::proximoDado)
                .containsExactlyInAnyOrder(tuple("Fogo", "2D6", "Cajado", null),
                        tuple("Cajado", "1D8", "Cajado", null));
        assertThat(resposta(item).dados()).hasSize(2);

        jdbc.update("UPDATE ficha_itens SET duracao_atual = 0 WHERE id = ?", item);
        sincronizar();
        assertThat(vidaService.getEstadoCombate(fichaId).dados()).isEmpty();
        assertThat(resposta(item).dados()).isEmpty();
    }

    @Test
    @DisplayName("Efeito próprio soma só neste item e sai exato; o catálogo e as outras fichas não mudam")
    void efeitoProprio() {
        ItemConfig espada = config("Espada");
        Long item = equipar(espada);
        Long outraFicha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Vizinho", null, null, null, null, null, null, false)).getId();
        sincronizar();
        FichaItem doVizinho = FichaItem.builder().ficha(entityManager.find(Ficha.class, outraFicha))
                .itemConfig(entityManager.find(ItemConfig.class, espada.getId())).nome("Espada").equipado(true)
                .build();
        entityManager.persist(doVizinho);
        sincronizar();
        fichaService.recalcularFicha(outraFicha);
        sincronizar();
        int antes = bonus(bba);
        String vizinho = numeros(outraFicha);

        Long efeito = efeitos.criar(fichaId, item,
                new FichaItemEfeitoRequest(AlvoEfeito.BONUS, bba.getId(), 1, "Espada afiada")).id();
        sincronizar();

        assertThat(bonus(bba)).isEqualTo(antes + 1);
        assertThat(origens(bba)).contains(tuple(TipoOrigem.ITEM, "Espada · Espada afiada", 1));
        assertThat(resposta(item).efeitosProprios()).singleElement().satisfies(e -> {
            assertThat(e.alvoNome()).isEqualTo("B.B.A");
            assertThat(e.valor()).isEqualTo(1);
        });
        assertThat(entityManager.find(ItemConfig.class, espada.getId()).getEfeitos()).isEmpty();
        fichaService.recalcularFicha(outraFicha);
        sincronizar();
        assertThat(numeros(outraFicha)).isEqualTo(vizinho);

        itemService.desequiparItem(fichaId, item, mestre.getId());
        sincronizar();
        assertThat(bonus(bba)).isEqualTo(antes);
        equipar(item);
        assertThat(bonus(bba)).isEqualTo(antes + 1);

        efeitos.atualizar(fichaId, item, efeito,
                new FichaItemEfeitoRequest(AlvoEfeito.BONUS, bba.getId(), 3, "Espada afiada"));
        sincronizar();
        assertThat(bonus(bba)).isEqualTo(antes + 3);
        efeitos.retirar(fichaId, item, efeito);
        sincronizar();
        assertThat(bonus(bba)).isEqualTo(antes);
        assertThat(resposta(item).efeitosProprios()).isEmpty();
    }

    @Test
    @DisplayName("Item sem catálogo aceita efeito negativo e ameaça, estável a cada recálculo")
    void semCatalogo() {
        FichaItem solto = FichaItem.builder().ficha(entityManager.find(Ficha.class, fichaId))
                .nome("Colar").peso(java.math.BigDecimal.ZERO).equipado(true).build();
        entityManager.persist(solto);
        sincronizar();
        AtributoConfig vigor = porSigla("VIG");
        int vigorAntes = total(vigor);
        int ameacaAntes = ameaca();

        efeitos.criar(fichaId, solto.getId(),
                new FichaItemEfeitoRequest(AlvoEfeito.ATRIBUTO, vigor.getId(), -2, "Maldição"));
        sincronizar();
        Long presenca = efeitos.criar(fichaId, solto.getId(),
                new FichaItemEfeitoRequest(AlvoEfeito.AMEACA, null, 3, "Presença")).id();
        for (int i = 0; i < 3; i++) {
            recalcular();
            assertThat(total(vigor)).isEqualTo(vigorAntes - 2);
            assertThat(ameaca()).isEqualTo(ameacaAntes + 3);
        }
        fechaSoma();

        efeitos.atualizar(fichaId, solto.getId(), presenca,
                new FichaItemEfeitoRequest(AlvoEfeito.AMEACA, null, -1, "Medo"));
        recalcular();
        assertThat(ameaca()).isEqualTo(Math.max(0, ameacaAntes - 1));
        fechaSoma();
    }

    @Test
    @DisplayName("Só o Mestre põe efeito, ficha encerrada recusa, pedido ruim é recusado e duplicar leva")
    void regrasDoEfeito() {
        Long item = equipar(config("Elmo"));
        var pedido = new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, 4, "Proteção");

        autenticar(jogador);
        assertThatThrownBy(() -> efeitos.criar(fichaId, item, pedido)).isInstanceOf(ForbiddenException.class);
        autenticar(mestre);
        for (var ruim : List.of(
                new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, 0, "Zero"),
                new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, 1000, "Muito"),
                new FichaItemEfeitoRequest(AlvoEfeito.BONUS, 999999L, 1, "Alvo de fora"))) {
            assertThatThrownBy(() -> efeitos.criar(fichaId, item, ruim)).isInstanceOf(BusinessException.class);
        }
        for (int i = 0; i < 20; i++) {
            efeitos.criar(fichaId, item, pedido);
        }
        assertThatThrownBy(() -> efeitos.criar(fichaId, item, pedido)).isInstanceOf(BusinessException.class);
        sincronizar();

        Long copia = fichaService.duplicar(fichaId, "Cópia", false).getId();
        sincronizar();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM ficha_item_efeitos e JOIN ficha_itens i ON i.id = e.ficha_item_id
                WHERE i.ficha_id = ? AND e.deleted_at IS NULL""", Integer.class, copia)).isEqualTo(20);

        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        sincronizar();
        assertThatThrownBy(() -> efeitos.criar(fichaId, item, pedido)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("A cópia nasce com os mesmos totais do original, contando os efeitos próprios dos itens")
    void copiaNasceComOsTotaisDoOriginal() {
        jdbc.update("UPDATE fichas SET nivel = 6 WHERE id = ?", fichaId);
        recalcular();
        String semEfeitos = totais(fichaId);
        Long item = equipar(config("Elmo"));
        for (var pedido : List.of(
                new FichaItemEfeitoRequest(AlvoEfeito.BONUS, bba.getId(), 4, "Gume"),
                new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, 7, "Vigor do aço"),
                new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, -1, "Rachadura"),
                new FichaItemEfeitoRequest(AlvoEfeito.AMEACA, null, -3, "Discrição"))) {
            efeitos.criar(fichaId, item, pedido);
            sincronizar();
        }
        String original = totais(fichaId);
        assertThat(original).isNotEqualTo(semEfeitos);

        Long copia = fichaService.duplicar(fichaId, "Cópia", false).getId();
        sincronizar();

        assertThat(totais(copia)).isEqualTo(original);
    }

    // ==================== APOIO ====================

    private String totais(Long ficha) {
        return numeros(ficha) + jdbc.queryForList("""
                SELECT v.vida_total, e.total AS essencia, a.total AS ameaca
                FROM ficha_vida v JOIN ficha_essencia e ON e.ficha_id = v.ficha_id
                JOIN ficha_ameaca a ON a.ficha_id = v.ficha_id WHERE v.ficha_id = ?""", ficha);
    }

    private void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }

    private int ameaca() {
        return jdbc.queryForObject("SELECT total FROM ficha_ameaca WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private String numeros(Long ficha) {
        return jdbc.queryForList("SELECT total FROM ficha_bonus WHERE ficha_id = ? ORDER BY bonus_config_id",
                Integer.class, ficha).toString();
    }

    private List<org.assertj.core.groups.Tuple> origens(BonusConfig config) {
        sincronizar();
        return resumo.getResumoComOrigens(fichaId).origens().bonus().stream()
                .filter(n -> n.configId().equals(config.getId()))
                .flatMap(n -> n.origens().stream())
                .map(o -> tuple(o.origem(), o.nome(), o.valor()))
                .toList();
    }

    /** Em cada número, as parcelas somam o total. */
    private void fechaSoma() {
        sincronizar();
        var origens = resumo.getResumoComOrigens(fichaId).origens();
        var numeros = new java.util.ArrayList<>(origens.atributos());
        numeros.add(origens.ameaca());
        assertThat(numeros).allSatisfy(n -> assertThat(n.origens().stream()
                .mapToInt(br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse::valor).sum())
                .as(n.nome()).isEqualTo(n.total()));
    }

    private ItemEfeito.ItemEfeitoBuilder formula(
            String formula, java.util.function.UnaryOperator<ItemEfeito.ItemEfeitoBuilder> alvo) {
        return alvo.apply(ItemEfeito.builder().tipoEfeito(TipoItemEfeito.FORMULA_CUSTOMIZADA).formula(formula));
    }

    private ItemConfig config(String nome, ItemEfeito.ItemEfeitoBuilder... efeitos) {
        ItemConfig config = ItemConfig.builder().jogo(entityManager.find(Jogo.class, jogo.getId())).nome(nome)
                .raridade(entityManager.find(RaridadeItemConfig.class, raridade.getId()))
                .tipo(entityManager.find(TipoItemConfig.class, tipo.getId()))
                .peso(java.math.BigDecimal.ZERO).nivelMinimo(1).ordemExibicao(90).build();
        entityManager.persist(config);
        for (ItemEfeito.ItemEfeitoBuilder efeito : efeitos) {
            entityManager.persist(efeito.itemConfig(config).build());
        }
        sincronizar();
        return entityManager.find(ItemConfig.class, config.getId());
    }

    private Long adicionar(ItemConfig config) {
        FichaItem item = FichaItem.builder().ficha(entityManager.find(Ficha.class, fichaId))
                .itemConfig(entityManager.find(ItemConfig.class, config.getId())).nome(config.getNome()).build();
        entityManager.persist(item);
        sincronizar();
        return item.getId();
    }

    private Long equipar(ItemConfig config) {
        Long id = adicionar(config);
        equipar(id);
        return id;
    }

    private void equipar(Long itemId) {
        itemService.equiparItem(fichaId, itemId, mestre.getId());
        sincronizar();
    }

    private FichaItemResponse resposta(Long itemId) {
        sincronizar();
        return detalhes.responder(entityManager.find(FichaItem.class, itemId));
    }

    private AtributoConfig porSigla(String sigla) {
        return entityManager.createQuery(
                        "select a from AtributoConfig a where a.jogo.id = :j and a.abreviacao = :s", AtributoConfig.class)
                .setParameter("j", jogo.getId()).setParameter("s", sigla).getSingleResult();
    }

    private void recalcular() {
        sincronizar();
        fichaService.recalcularFicha(fichaId);
        sincronizar();
    }

    private int total(AtributoConfig atributo) {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, atributo.getId());
    }

    private int bonus(BonusConfig config) {
        return jdbc.queryForObject("SELECT total FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?",
                Integer.class, fichaId, config.getId());
    }

    private int vida() {
        return jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
