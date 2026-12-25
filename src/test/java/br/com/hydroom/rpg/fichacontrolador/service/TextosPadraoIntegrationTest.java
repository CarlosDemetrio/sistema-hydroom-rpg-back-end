package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultItensProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultRacasProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultVantagensProvider;
import br.com.hydroom.rpg.fichacontrolador.controller.FichaItemController;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.TipoItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.VantagemConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Configuração padrão: textos e carga")
class TextosPadraoIntegrationTest {

    private static final Pattern SEM_ACENTO = Pattern.compile(
            "(?U)\\b(nivel|niveis|nao|apos|acao|acoes|reacao|reacoes|magic[oa]s?|fisic[oa]s?|forca|percepcao|especific[oa]"
                    + "|raciocinio|memoria|saude|indole|interceptacao|deflexao|sobrevivencia|dominio"
                    + "|agucados|inteligencia|concentracao|rapido|fotografica|heranca|oficios?|vinculo|organizacao"
                    + "|ultimo|escaramuca|previsao|letal nao|difusa atencao|atencao|numeric[oa]|eidetica|adaptacao"
                    + "|atmosferica|estomago|dragao|resiliencia|espirito|inabalavel|civilizacao|bracos|manipulacao"
                    + "|logico|aptidoes|avancad[oa]s|precisao|substancias|toxicas|igneas|eficiencia|existencia"
                    + "|doencas|debilitacoes|recuperacao|restricoes|resistencia|proficiencia|area|runicos|voo sustentado nao"
                    + "|media|pocao|municao|protecao|essencia|feiticos|ladroa|iluminacao|oleo|racao"
                    + "|antidoto|minima|maos|artesao|historia|epico|lendario|unico|criacao|referencia|aco|gibao"
                    + "|multiplos|maxima|contusao|consumivel|negociacao|pressao|instantanea|calculo|manifestacao|profissao|influencia|baixissimo|camisao|lanca|versatil|consumiveis|dificil|terreno dificil)\\b",
            Pattern.CASE_INSENSITIVE);

    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService fichaItemService;

    @Autowired
    private CargaService cargaService;
    @Autowired private FichaItemController fichaItemController;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private DefaultVantagensProvider vantagens;
    @Autowired private DefaultClassesProvider classes;
    @Autowired private DefaultRacasProvider racas;
    @Autowired private DefaultItensProvider itens;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultProspeccoesProvider prospeccoes;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Jogo jogo;

    @BeforeEach
    void setUp() {
        String sufixo = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Textos").email(sufixo + "@test.com")
                .provider("google").providerId(sufixo).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                mestre.getEmail(), "n/a", AuthorityUtils.createAuthorityList("ROLE_MESTRE")));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Textos " + sufixo).build());
    }

    @Test
    @DisplayName("Todas as vantagens padrão entram com descrição e efeito, e as ligações resolvem")
    void vantagensGravadasELigadas() {
        List<VantagemConfig> gravadas = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());

        assertThat(gravadas).hasSameSizeAs(vantagens.getVantagens()).allSatisfy(v -> {
            assertThat(v.getDescricao()).as(v.getSigla()).isNotBlank();
            assertThat(v.getDescricaoEfeito()).as(v.getSigla()).isNotBlank();
        });
        assertThat(ligacoes("classe_vantagem_predefinida", "classe_personagem_id", "classes_personagem"))
                .isEqualTo(classes.get().stream().mapToInt(c -> c.getVantagemPreDefinidaDefaults().size()).sum());
        assertThat(ligacoes("raca_vantagem_predefinida", "raca_id", "racas"))
                .isEqualTo(racas.getRacas().stream().mapToInt(r -> r.getVantagemPreDefinidaDefaults().size()).sum());
    }

    @Test
    @DisplayName("Textos padrão acentuados e sem a sigla D.UP")
    void textosEmPortugues() {
        List<String> textos = new ArrayList<>();
        for (VantagemConfigDTO v : vantagens.getVantagens()) {
            textos.add(v.getNome());
            textos.add(v.getDescricao());
            textos.add(v.getValorBonusFormula());
            v.getEfeitos().forEach(e -> textos.add(e.descricaoEfeito()));
        }
        itens.getTipos().stream().map(TipoItemConfigDefault::nome).forEach(textos::add);
        itens.getItens().forEach(i -> Stream.of(i.nome(), i.tipoNome(), i.propriedades()).forEach(textos::add));
        itens.getRaridades().forEach(r -> Stream.of(r.nome(), r.descricao()).forEach(textos::add));

        prospeccoes.get().forEach(d -> textos.add(d.getDescricao()));

        assertThat(textos).filteredOn(t -> SEM_ACENTO.matcher(t).find() || t.contains("D.UP")).isEmpty();
        assertThat(textos).allSatisfy(t -> assertThat(t.length()).isLessThanOrEqualTo(500));
    }

    @Test
    @DisplayName("Efeito cita o nome por extenso antes da sigla")
    void siglaComNomePorExtenso() {
        assertThat(vantagens.getVantagens())
                .flatExtracting(v -> Stream.concat(Stream.of(v.getValorBonusFormula()),
                        v.getEfeitos().stream().map(e -> e.descricaoEfeito())).toList())
                .allSatisfy(efeito -> {
                    String t = String.valueOf(efeito);
                    if (t.contains("B.B.A")) assertThat(t).contains("Bônus Base de Ataque (B.B.A)");
                    if (t.contains("B.B.M")) assertThat(t).contains("Bônus Base Mágico (B.B.M)");
                });
    }

    @Test
    @DisplayName("Carga: 8 kg por ponto de Força no padrão, pela fórmula que o Mestre editar")
    void cargaPelaFormula() {
        Long fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Carregador", null, null, null, null, null, null, false)).getId();
        AtributoConfig forca = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "FOR".equals(a.getAbreviacao())).findFirst().orElseThrow();
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 1 WHERE ficha_id = ? AND atributo_config_id = ?",
                fichaId, forca.getId());
        fichaService.recalcularFicha(fichaId);
        fichaItemService.adicionarItemCustomizado(fichaId, pedra(jdbc.queryForObject(
                "SELECT MIN(id) FROM raridade_item_configs WHERE jogo_id = ?", Long.class, jogo.getId())),
                mestre.getId());
        sincronizar();

        assertThat(carga(fichaId)).isEqualByComparingTo("8");
        assertThat(mochila(fichaId).capacidadeCarga()).isEqualByComparingTo("8");
        assertThat(mochila(fichaId).sobrecarregado()).isTrue();

        formula(forca.getId(), "total * 3 + 10");
        assertThat(carga(fichaId)).isEqualByComparingTo("13");

        for (String semConta : new String[]{null, "  ", "total * ", "total - 100"}) {
            formula(forca.getId(), semConta);
            assertThat(carga(fichaId)).as(semConta).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(mochila(fichaId).sobrecarregado()).as(semConta).isFalse();
        }
    }

    @Test
    @DisplayName("Fórmulas padrão continuam com as variáveis sem acento")
    void formulasIntactas() {
        assertThat(vantagens.getVantagens()).allSatisfy(v -> {
            assertThat(v.getFormulaCusto()).as(v.getSigla()).matches("[\\x00-\\x7F]+");
            v.getEfeitos().forEach(e -> assertThat(String.valueOf(e.formula())).as(v.getSigla())
                    .matches("[\\x00-\\x7F]+"));
        });
    }

    // ==================== HELPERS ====================

    private static FichaItemCustomizadoRequest pedra(Long raridadeId) {
        return new FichaItemCustomizadoRequest("Pedra", raridadeId, new BigDecimal("9"), 1, null);
    }

    private BigDecimal carga(Long fichaId) {
        return cargaService.limite(fichaId);
    }

    private br.com.hydroom.rpg.fichacontrolador.dto.response.FichaInventarioResponse mochila(Long fichaId) {
        return fichaItemController.listarInventario(fichaId).getBody();
    }

    private void formula(Long atributoId, String formula) {
        sincronizar();
        AtributoConfig config = atributoRepository.findById(atributoId).orElseThrow();
        config.setFormulaImpeto(formula);
        sincronizar();
    }

    private int ligacoes(String tabela, String coluna, String dona) {
        sincronizar();
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela + " l JOIN " + dona + " d ON d.id = l." + coluna
                + " WHERE d.jogo_id = ?", Integer.class, jogo.getId());
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
