package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaPreviewRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigensFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("De onde vem cada número da ficha")
class FichaOrigensIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private FichaPreviewService previewService;
    @Autowired private FichaItemService fichaItemService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private ConfiguracaoAptidaoRepository aptidaoRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private RacaBonusAtributoRepository racaBonusRepository;
    @Autowired private ClasseBonusRepository classeBonusRepository;
    @Autowired private ClasseAptidaoBonusRepository classeAptidaoRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemEfeitoRepository efeitoRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private TipoItemConfigRepository tipoItemRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private ItemEfeitoRepository itemEfeitoRepository;
    @Autowired private FichaVisibilidadeRepository visibilidadeRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Jogo jogo;
    private Long fichaId;
    private AtributoConfig vigor;
    private AptidaoConfig aptidao;
    private BonusConfig bonus;

    @BeforeEach
    void montarPersonagem() {
        String sufixo = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Origens").email(sufixo + "@test.com")
                .provider("google").providerId(sufixo).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Origens " + sufixo).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, null, null, null, null, false)).getId();

        vigor = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow();
        aptidao = aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(b -> b.getFormulaBase() != null && !b.getFormulaBase().isBlank())
                .findFirst().orElseThrow();

        Raca raca = racaRepository.save(Raca.builder().jogo(jogo).nome("Raça de teste").ordemExibicao(99).build());
        racaBonusRepository.save(RacaBonusAtributo.builder().raca(raca).atributo(vigor).bonus(-1).build());
        ClassePersonagem classe = classeRepository.save(
                ClassePersonagem.builder().jogo(jogo).nome("Classe de teste").ordemExibicao(99).build());
        classeBonusRepository.save(ClasseBonus.builder()
                .classe(classe).bonus(bonus).valorPorNivel(new BigDecimal("2.00")).build());
        classeAptidaoRepository.save(ClasseAptidaoBonus.builder().classe(classe).aptidao(aptidao).bonus(3).build());

        VantagemConfig treino = vantagem("Muralha de teste", TipoVantagem.VANTAGEM);
        VantagemConfig pacto = vantagem("Pacto de teste", TipoVantagem.INSOLITUS);
        for (VantagemConfig config : List.of(treino, pacto)) {
            efeito(config, TipoEfeito.BONUS_ATRIBUTO, 2);
            efeito(config, TipoEfeito.BONUS_APTIDAO, 1);
            efeito(config, TipoEfeito.BONUS_DERIVADO, 1);
            efeito(config, TipoEfeito.BONUS_VIDA, 4);
            efeito(config, TipoEfeito.BONUS_ESSENCIA, 2);
        }

        Ficha ficha = fichaRepository.findById(fichaId).orElseThrow();
        ficha.setRaca(raca);
        ficha.setClasse(classe);
        ficha.setRenascimentos(1);
        for (VantagemConfig config : List.of(treino, pacto)) {
            fichaVantagemRepository.save(FichaVantagem.builder()
                    .ficha(ficha).vantagemConfig(config).nivelAtual(1).custoPago(0).build());
        }
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 5, nivel = 2 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_aptidoes SET base = 2, sorte = 1 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_bonus SET gloria = 1, outros = -1 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_vida SET outros = 3 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_essencia SET outros = 1 WHERE ficha_id = ?", fichaId);

        equiparAnel(mestre);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
    }

    @Test
    @DisplayName("A soma das origens é o total gravado em todos os números")
    void somaDasOrigensFechaComOTotal() {
        OrigensFichaResponse origens = origens();

        assertThat(origens.atributos()).hasSize(contar("ficha_atributos"));
        assertThat(origens.aptidoes()).hasSize(contar("ficha_aptidoes"));
        assertThat(origens.bonus()).hasSize(contar("ficha_bonus"));
        assertThat(todos(origens)).allSatisfy(n ->
                assertThat(soma(n.origens())).as("%s", n.nome()).isEqualTo(n.total()));
        assertThat(origens.vida().total()).isEqualTo(numero("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?"));
        assertThat(origens.essencia().total()).isEqualTo(numero("SELECT total FROM ficha_essencia WHERE ficha_id = ?"));
    }

    @Test
    @DisplayName("Cada parcela diz a origem e o nome, penalidade negativa e Insólitus marcado")
    void parcelasComOrigemENome() {
        OrigensFichaResponse origens = origens();

        assertThat(porConfig(origens.atributos(), vigor.getId()).origens())
                .extracting(OrigemValorResponse::origem, OrigemValorResponse::nome,
                        OrigemValorResponse::valor, OrigemValorResponse::insolitus)
                .containsExactlyInAnyOrder(
                        tuple(TipoOrigem.PONTOS, "Pontos", 5, false),
                        tuple(TipoOrigem.NIVEL, "Nível", 2, false),
                        tuple(TipoOrigem.RACA, "Raça de teste", -1, false),
                        tuple(TipoOrigem.VANTAGEM, "Muralha de teste", 2, false),
                        tuple(TipoOrigem.VANTAGEM, "Pacto de teste", 2, true),
                        tuple(TipoOrigem.ITEM, "Anel de ferro de teste", 1, false));

        List<OrigemValorResponse> doBonus = porConfig(origens.bonus(), bonus.getId()).origens();
        assertThat(doBonus).extracting(OrigemValorResponse::origem).contains(
                TipoOrigem.CLASSE, TipoOrigem.VANTAGEM, TipoOrigem.ITEM, TipoOrigem.FORMULA, TipoOrigem.OUTROS)
                .doesNotContain(TipoOrigem.RACA);
        assertThat(doBonus).filteredOn(o -> o.origem() == TipoOrigem.FORMULA).singleElement().satisfies(o -> {
            assertThat(o.formula()).isEqualTo(bonus.getFormulaBase());
            Map<String, Integer> esperados = new LinkedHashMap<>();
            atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                    .map(AtributoConfig::getAbreviacao)
                    .filter(sigla -> o.formula().matches(".*\\b" + sigla + "\\b.*"))
                    .forEach(sigla -> esperados.put(sigla, totalDoAtributo(sigla)));
            assertThat(esperados).isNotEmpty();
            assertThat(o.atributos()).containsExactlyInAnyOrderEntriesOf(esperados);
        });

        parcelas(porConfig(origens.aptidoes(), aptidao.getId())).containsExactlyInAnyOrder(
                tuple(TipoOrigem.PONTOS, "Pontos", 2, false),
                tuple(TipoOrigem.OUTROS, "Sorte", 1, false),
                tuple(TipoOrigem.CLASSE, "Classe de teste", 3, false),
                tuple(TipoOrigem.VANTAGEM, "Muralha de teste", 1, false),
                tuple(TipoOrigem.VANTAGEM, "Pacto de teste", 1, true),
                tuple(TipoOrigem.ITEM, "Anel de ferro de teste", 1, false));

        int nivel = numero("SELECT nivel FROM fichas WHERE id = ?");
        parcelas(porConfig(origens.bonus(), bonus.getId())).containsExactlyInAnyOrder(
                tuple(TipoOrigem.FORMULA, "Fórmula", baseDoBonus(), false),
                tuple(TipoOrigem.CLASSE, "Classe de teste", 2 * nivel, false),
                tuple(TipoOrigem.VANTAGEM, "Muralha de teste", 1, false),
                tuple(TipoOrigem.VANTAGEM, "Pacto de teste", 1, true),
                tuple(TipoOrigem.ITEM, "Anel de ferro de teste", 1, false),
                tuple(TipoOrigem.GLORIA, "Glória", 1, false),
                tuple(TipoOrigem.OUTROS, "Outros", -1, false));

        int vigorTotal = totalDoAtributo("VIG");
        parcelas(origens.vida()).containsExactlyInAnyOrder(
                tuple(TipoOrigem.FORMULA, vigor.getNome(), vigorTotal, false),
                tuple(TipoOrigem.NIVEL, "Nível", nivel, false),
                tuple(TipoOrigem.OUTROS, "Renascimentos", 1, false),
                tuple(TipoOrigem.OUTROS, "Outros", 3, false),
                tuple(TipoOrigem.VANTAGEM, "Muralha de teste", 4, false),
                tuple(TipoOrigem.VANTAGEM, "Pacto de teste", 4, true),
                tuple(TipoOrigem.ITEM, "Anel de ferro de teste", 1, false));

        int sabedoriaTotal = totalDoAtributo("SAB");
        String sabedoria = atributo("SAB").getNome();
        parcelas(origens.essencia()).containsExactlyInAnyOrder(
                tuple(TipoOrigem.FORMULA, "(" + vigor.getNome() + " + " + sabedoria + ") / 2",
                        (vigorTotal + sabedoriaTotal) / 2, false),
                tuple(TipoOrigem.NIVEL, "Nível", nivel, false),
                tuple(TipoOrigem.OUTROS, "Renascimentos", 1, false),
                tuple(TipoOrigem.OUTROS, "Outros", 1, false),
                tuple(TipoOrigem.VANTAGEM, "Muralha de teste", 2, false),
                tuple(TipoOrigem.VANTAGEM, "Pacto de teste", 2, true),
                tuple(TipoOrigem.ITEM, "Anel de ferro de teste", 1, false));
        assertThat(formulaDe(origens.essencia()).atributos())
                .containsOnly(entry("VIG", vigorTotal), entry("SAB", sabedoriaTotal));
        assertThat(formulaDe(origens.vida()).atributos()).containsOnly(entry("VIG", vigorTotal));

        assertThat(todos(origens)).flatExtracting(OrigensFichaResponse.Numero::origens)
                .noneMatch(o -> o.valor() == 0);
    }

    @Test
    @DisplayName("Dois efeitos da mesma vantagem no mesmo número viram uma parcela só")
    void mesmaFonteViraUmaParcela() {
        VantagemConfig treino = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> v.getNome().equals("Muralha de teste")).findFirst().orElseThrow();
        efeito(treino, TipoEfeito.BONUS_DERIVADO, 5);
        efeito(treino, TipoEfeito.BONUS_VIDA, 5);
        sincronizar();
        fichaService.recalcularFicha(fichaId);

        OrigensFichaResponse origens = origens();

        assertThat(porConfig(origens.bonus(), bonus.getId()).origens())
                .filteredOn(o -> o.nome().equals("Muralha de teste"))
                .extracting(OrigemValorResponse::valor).containsExactly(6);
        assertThat(origens.vida().origens())
                .filteredOn(o -> o.nome().equals("Muralha de teste"))
                .extracting(OrigemValorResponse::valor).containsExactly(9);
    }

    @Test
    @DisplayName("Fórmula com sigla em minúscula, número colado e nível mostra tudo o que usou")
    void formulaMostraTudoOQueUsou() {
        jdbc.update("UPDATE bonus_config SET formula_base = 'nivel + vig + 2SAB' WHERE id = ?", bonus.getId());
        sincronizar();
        fichaService.recalcularFicha(fichaId);

        var numero = porConfig(origens().bonus(), bonus.getId());

        int nivel = numero("SELECT nivel FROM fichas WHERE id = ?");
        int vig = totalDoAtributo("VIG");
        int sab = totalDoAtributo("SAB");
        assertThat(formulaDe(numero).valor()).isEqualTo(nivel + vig + 2 * sab);
        assertThat(formulaDe(numero).atributos())
                .containsOnly(entry("nivel", nivel), entry("VIG", vig), entry("SAB", sab));
    }

    @Test
    @DisplayName("Respostas de escrita não calculam origens")
    void respostaDeEscritaSemOrigens() {
        sincronizar();

        assertThat(resumoService.getResumo(fichaId).origens()).isNull();
    }

    @Test
    @DisplayName("Preview vazio e leitura da ficha dão as mesmas origens")
    void previewELeituraIguais() {
        OrigensFichaResponse lida = origens();
        sincronizar();
        FichaPreviewResponse preview = previewService.simular(fichaId,
                new FichaPreviewRequest(null, null, null));

        assertThat(preview.atributos()).allSatisfy(a -> assertThat(a.origens())
                .isEqualTo(porId(lida.atributos(), a.fichaAtributoId()).origens()));
        assertThat(preview.aptidoes()).hasSameSizeAs(lida.aptidoes()).allSatisfy(a -> assertThat(a.origens())
                .isEqualTo(porId(lida.aptidoes(), a.fichaAptidaoId()).origens()));
        assertThat(preview.bonus()).allSatisfy(b -> assertThat(b.origens())
                .isEqualTo(porId(lida.bonus(), b.fichaBonusId()).origens()));
        assertThat(preview.vida().origens()).isEqualTo(lida.vida().origens());
        assertThat(preview.essencia().origens()).isEqualTo(lida.essencia().origens());
    }

    @Test
    @DisplayName("Ficha morta com configuração mudada: o número que não fecha vem sem origens")
    void fichaMortaSemContaErrada() {
        int gravado = porConfig(origens().atributos(), vigor.getId()).total();
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        jdbc.update("UPDATE raca_bonus_atributos SET bonus = -4 WHERE atributo_id = ? AND bonus = -1", vigor.getId());

        var numero = porConfig(origens().atributos(), vigor.getId());

        assertThat(numero.origens()).isEmpty();
        assertThat(numero.total()).isEqualTo(gravado);
        assertThat(porConfig(origens().aptidoes(), aptidao.getId()).origens()).isNotEmpty();
    }

    @Test
    @DisplayName("Ficha viva com total que não fecha também não mostra conta errada")
    void fichaVivaComTotalErrado() {
        jdbc.update("UPDATE ficha_vida SET vida_total = vida_total + 7 WHERE ficha_id = ?", fichaId);

        assertThat(origens().vida().origens()).isEmpty();
    }

    @Test
    @DisplayName("NPC: origens só para o Mestre; o jogador com acesso não lê os números e o ADMIN os lê sem parcelas")
    void origensDeNpcSoParaOMestre() {
        String sufixo = UUID.randomUUID().toString();
        Usuario jogador = usuarioRepository.save(Usuario.builder()
                .nome("Jogador Origens").email(sufixo + "@test.com")
                .provider("google").providerId(sufixo).role("JOGADOR").build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador).build());
        jdbc.update("UPDATE fichas SET is_npc = true, jogador_id = NULL WHERE id = ?", fichaId);
        sincronizar();
        visibilidadeRepository.save(FichaVisibilidade.builder()
                .ficha(fichaRepository.findById(fichaId).orElseThrow()).jogadorId(jogador.getId()).build());

        assertThat(todos(origens())).anySatisfy(n -> assertThat(n.origens()).isNotEmpty());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(jogador.getEmail(), "n/a"));
        assertThatThrownBy(this::origens).isInstanceOf(ForbiddenException.class);

        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                jogador.getEmail(), "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        OrigensFichaResponse doAdmin = origens();

        assertThat(todos(doAdmin)).isNotEmpty().allSatisfy(n -> assertThat(n.origens()).isEmpty());
        assertThat(doAdmin.vida().total()).isPositive();
        assertThatThrownBy(() -> previewService.simular(fichaId, new FichaPreviewRequest(null, null, null)))
                .isInstanceOf(ForbiddenException.class);
    }

    // ==================== HELPERS ====================

    private OrigensFichaResponse origens() {
        sincronizar();
        return resumoService.getResumoComOrigens(fichaId).origens();
    }

    private static org.assertj.core.api.ListAssert<org.assertj.core.groups.Tuple> parcelas(
            OrigensFichaResponse.Numero numero) {
        return (org.assertj.core.api.ListAssert<org.assertj.core.groups.Tuple>) assertThat(numero.origens())
                .extracting(OrigemValorResponse::origem, OrigemValorResponse::nome,
                        OrigemValorResponse::valor, OrigemValorResponse::insolitus);
    }

    private static OrigemValorResponse formulaDe(OrigensFichaResponse.Numero numero) {
        return numero.origens().stream().filter(o -> o.origem() == TipoOrigem.FORMULA).findFirst().orElseThrow();
    }

    private AtributoConfig atributo(String sigla) {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> sigla.equals(a.getAbreviacao())).findFirst().orElseThrow();
    }

    private int totalDoAtributo(String sigla) {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, atributo(sigla).getId());
    }

    private int baseDoBonus() {
        return jdbc.queryForObject("SELECT base FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?",
                Integer.class, fichaId, bonus.getId());
    }

    private static List<OrigensFichaResponse.Numero> todos(OrigensFichaResponse o) {
        var numeros = new java.util.ArrayList<OrigensFichaResponse.Numero>();
        numeros.addAll(o.atributos());
        numeros.addAll(o.aptidoes());
        numeros.addAll(o.bonus());
        numeros.add(o.vida());
        numeros.add(o.essencia());
        return numeros;
    }

    private static OrigensFichaResponse.Numero porConfig(List<OrigensFichaResponse.Numero> numeros, Long configId) {
        return numeros.stream().filter(n -> n.configId().equals(configId)).findFirst().orElseThrow();
    }

    private static OrigensFichaResponse.Numero porId(List<OrigensFichaResponse.Numero> numeros, Long id) {
        return numeros.stream().filter(n -> n.id().equals(id)).findFirst().orElseThrow();
    }

    private static int soma(List<OrigemValorResponse> parcelas) {
        return parcelas.stream().mapToInt(OrigemValorResponse::valor).sum();
    }

    private int contar(String tabela) {
        return numero("SELECT COUNT(*) FROM " + tabela + " WHERE ficha_id = ?");
    }

    private int numero(String sql) {
        return jdbc.queryForObject(sql, Integer.class, fichaId);
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private VantagemConfig vantagem(String nome, TipoVantagem tipo) {
        return vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).tipoVantagem(tipo).formulaCusto("1").ordemExibicao(99).build());
    }

    private void efeito(VantagemConfig config, TipoEfeito tipo, int valor) {
        efeitoRepository.save(VantagemEfeito.builder()
                .vantagemConfig(config)
                .tipoEfeito(tipo)
                .atributoAlvo(tipo == TipoEfeito.BONUS_ATRIBUTO ? vigor : null)
                .aptidaoAlvo(tipo == TipoEfeito.BONUS_APTIDAO ? aptidao : null)
                .bonusAlvo(tipo == TipoEfeito.BONUS_DERIVADO ? bonus : null)
                .valorFixo(BigDecimal.valueOf(valor))
                .build());
    }

    private void equiparAnel(Usuario mestre) {
        RaridadeItemConfig raridade = raridadeRepository.save(RaridadeItemConfig.builder()
                .jogo(jogo).nome("Rara de teste").cor("#9d9d9d").ordemExibicao(99).podeJogadorAdicionar(true).build());
        TipoItemConfig tipo = tipoItemRepository.save(TipoItemConfig.builder()
                .jogo(jogo).nome("Anel de teste").categoria(CategoriaItem.ARMA).requerDuasMaos(false)
                .ordemExibicao(99).build());
        ItemConfig anel = itemRepository.save(ItemConfig.builder()
                .jogo(jogo).nome("Anel de ferro de teste").raridade(raridade).tipo(tipo)
                .peso(new BigDecimal("0.10")).nivelMinimo(1).ordemExibicao(99).build());
        for (TipoItemEfeito efeito : List.of(TipoItemEfeito.BONUS_ATRIBUTO, TipoItemEfeito.BONUS_APTIDAO,
                TipoItemEfeito.BONUS_DERIVADO, TipoItemEfeito.BONUS_VIDA, TipoItemEfeito.BONUS_ESSENCIA)) {
            itemEfeitoRepository.save(ItemEfeito.builder()
                    .itemConfig(anel)
                    .tipoEfeito(efeito)
                    .atributoAlvo(efeito == TipoItemEfeito.BONUS_ATRIBUTO ? vigor : null)
                    .aptidaoAlvo(efeito == TipoItemEfeito.BONUS_APTIDAO ? aptidao : null)
                    .bonusAlvo(efeito == TipoItemEfeito.BONUS_DERIVADO ? bonus : null)
                    .valorFixo(1)
                    .build());
        }
        sincronizar();
        FichaItem item = fichaItemService.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(anel.getId(), 1, null, false), mestre.getId());
        fichaItemService.equiparItem(fichaId, item.getId(), mestre.getId());
    }
}
