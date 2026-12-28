package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.ArrayList;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Validator;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.TreeMap;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseVantagemPreDefinidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
@ActiveProfiles("test")
@DisplayName("Jogo novo nasce com a configuração padrão completa")
class JogoPadraoCompletoIntegrationTest {

    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider classesProntas;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private MoedaConfigService moedaService;
    @Autowired private MoedaConfigRepository moedaRepository;
    @Autowired private ConfigExportImportService exportacao;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private ItemConfigMapper itemMapper;
    @Autowired private JsonMapper json;
    @Autowired private Validator validator;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager entityManager;
    @Autowired private HabilidadeConfigRepository habilidadeRepository;
    @Autowired private HabilidadeConfigService habilidades;
    @Autowired private DefaultHabilidadesProvider habilidadesProvider;

    private Usuario mestre;

    private Jogo jogo;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Padrão")
                .email(id + "@test.com")
                .provider("google")
                .providerId(id)
                .role("MESTRE")
                .build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + id).build());
    }

    @Test
    @DisplayName("os tipos de aptidão do jogo novo saem escritos como palavras")
    void tiposDeAptidaoComNomeLegivel() {
        assertThat(jdbc.queryForList("select nome from tipo_aptidao where jogo_id = ? order by ordem_exibicao",
                String.class, jogo.getId())).containsExactly("Física", "Mental");
    }

    @Test
    @DisplayName("Toda vantagem pré-definida de classe do provider existe no jogo criado")
    void vantagensPreDefinidasDeClasse_saoCriadas() {
        var classes = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());

        for (var dto : classesProntas.comoClasses()) {
            var classe = classes.stream().filter(c -> c.getNome().equals(dto.getNome())).findFirst().orElseThrow();
            assertThat(classeVantagemRepository.findByClassePersonagemIdOrderByNivelAscIdAsc(classe.getId()))
                    .as(dto.getNome())
                    .hasSize(dto.getVantagemPreDefinidaDefaults().size());
        }
    }

    @Test
    @DisplayName("Jogo novo tem todas as habilidades prontas em cada classe, com as evoluções ligadas")
    void habilidadesProntas() {
        Map<Long, Long> porClasse = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.groupingBy(h -> h.getClasseIds().getFirst(), Collectors.counting()));
        Map<Long, Long> noArquivo = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(ClassePersonagem::getId, c -> habilidadesProvider.get().stream()
                        .filter(h -> h.classes().getFirst().equals(c.getNome())).count()));
        assertThat(porClasse).isEqualTo(noArquivo);

        var todas = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        long evolucoes = habilidadesProvider.get().stream().filter(h -> h.evoluiDe() != null).count();
        assertThat(todas.stream().filter(h -> h.getEvoluiDe() != null).count()).isEqualTo(evolucoes).isPositive();
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    @DisplayName("Trazer as prontas duas vezes não duplica; a homônima do Mestre fica igual e é a anterior")
    void trazerHabilidades() {
        ClassePersonagem cacador = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals("Caçador")).findFirst().orElseThrow();
        var doJogo = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        HabilidadeConfig firme = doJogo.stream().filter(h -> h.getNome().equals("Caçador Migrante")).findFirst()
                .orElseThrow();
        HabilidadeConfig quebra = doJogo.stream().filter(h -> h.getNome().equals("A Grande Migração")).findFirst()
                .orElseThrow();
        habilidadeRepository.deleteAll(doJogo.stream()
                .filter(h -> h.getClasseIds().contains(cacador.getId()) && h != firme)
                .sorted(Comparator.comparing(HabilidadeConfig::getNivelMinimo).reversed()).toList());
        // A do Mestre: mesmo nome, sem classe
        firme.setClasseIds(new ArrayList<>());
        firme.setNivelMinimo(null);
        firme.setDanoEfeito("do Mestre");
        entityManager.flush();
        entityManager.clear();
        assertThat(habilidades.padraoPorClasse(jogo)).filteredOn(p -> p.classe().equals("Caçador"))
                .singleElement().satisfies(p -> assertThat(p).extracting("total", "faltam").containsExactly(13, 12));

        assertThat(habilidades.criarPadrao(jogo, List.of(cacador.getId()))).hasSize(12);
        entityManager.flush();
        entityManager.clear();

        assertThat(habilidades.criarPadrao(jogo, List.of(cacador.getId()))).isEmpty();
        assertThat(habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId())).hasSize(habilidadesProvider.get().size());
        HabilidadeConfig mestreFirme = habilidadeRepository.findById(firme.getId()).orElseThrow();
        assertThat(mestreFirme.getDanoEfeito()).isEqualTo("do Mestre");
        assertThat(mestreFirme.getClasseIds()).isEmpty();
        assertThat(habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(h -> h.getNome().equals(quebra.getNome())).findFirst().orElseThrow().getEvoluiDe().getId())
                .isEqualTo(firme.getId());
    }

    @Test
    @DisplayName("Jogo novo tem os 302 itens e nenhum efeito ou requisito se perde")
    void catalogoCompleto() throws Exception {
        JsonNode itens;
        try (var entrada = new ClassPathResource("defaults/itens-padrao.json").getInputStream()) {
            itens = JsonMapper.shared().readTree(entrada).get("itens");
        }
        Map<String, List<Integer>> esperado = new TreeMap<>();
        itens.forEach(i -> esperado.put(i.get("nome").asString(),
                List.of(i.get("efeitos").size(), i.get("requisitos").size())));
        sincronizar();

        Map<String, List<Integer>> gravado = new TreeMap<>();
        itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).forEach(i -> gravado.put(i.getNome(),
                List.of(i.getEfeitos().size(), i.getRequisitos().size())));

        assertThat(gravado).hasSize(302).isEqualTo(esperado);
        assertThat(entityManager.createQuery("select count(e) from ItemEfeito e where e.itemConfig.jogo.id = :j "
                        + "and e.tipoEfeito = :t and e.aptidaoAlvo is null", Long.class)
                .setParameter("j", jogo.getId()).setParameter("t", TipoItemEfeito.BONUS_APTIDAO)
                .getSingleResult()).isZero();
    }

    @Test
    @DisplayName("Equipados, Ferramentas de Ladrão dão +2 em mecanismos e Placa Completa tira 3 de furtividade")
    void efeitoEmAptidao() {
        Long ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, null, null, null, null, false)).getId();
        sincronizar();
        jdbc.update("UPDATE fichas SET nivel = 20 WHERE id = ?", ficha);
        jdbc.update("UPDATE ficha_atributos SET base = 20 WHERE ficha_id = ?", ficha);
        jdbc.update("UPDATE ficha_aptidoes SET base = 10 WHERE ficha_id = ?", ficha);

        Long ferramentas = equipar(ficha, "Ferramentas de Ladrão");
        int mecanismos = aptidao(ficha, "Operação de Mecanismos");
        itemService.desequiparItem(ficha, ferramentas, mestre.getId());
        sincronizar();
        assertThat(mecanismos - aptidao(ficha, "Operação de Mecanismos")).isEqualTo(2);

        Long placa = equipar(ficha, "Placa Completa");
        int furtividade = aptidao(ficha, "Furtividade");
        itemService.desequiparItem(ficha, placa, mestre.getId());
        sincronizar();
        assertThat(furtividade - aptidao(ficha, "Furtividade")).isEqualTo(-3);
    }

    @Test
    @DisplayName("O Bronze é a moeda do catálogo e nenhum mágico tem preço quebrado")
    void precoEmBronze() {
        assertThat(moedaService.listar(jogo.getId())).filteredOn(MoedaConfig::isPrecoCatalogo)
                .extracting(MoedaConfig::getNome).containsExactly("Bronze");
        assertThat(item(jogo.getId(), "Adaga").getValor()).isEqualTo(6_000);
        assertThat(item(jogo.getId(), "Espada Longa").getValor()).isEqualTo(50_000);
        assertThat(item(jogo.getId(), "Flecha").getValor()).isEqualTo(100);
        assertThat(item(jogo.getId(), "Passo Entre Mundos").getValor()).isEqualTo(1_250_000_000);
    }

    @Test
    @DisplayName("Exportar, importar e duplicar mantêm o ícone; alterar outro campo também")
    void iconeViajaComOItem() throws Exception {
        String icone = item(jogo.getId(), "Adaga").getIcone();
        assertThat(icone).isEqualTo("lorc/plain-dagger");

        String arquivo = json.writeValueAsString(exportacao.exportar(jogo.getId()));
        Jogo destino = jogoVazio();
        exportacao.importar(destino.getId(), json.readValue(arquivo, ConfigImportRequest.class));
        Long copia = duplicacao.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();

        assertThat(item(destino.getId(), "Adaga").getIcone()).isEqualTo(icone);
        ItemConfig duplicado = item(copia, "Adaga");
        assertThat(duplicado.getIcone()).isEqualTo(icone);

        itemMapper.updateEntity(new ItemConfigUpdateRequest(
                "Adaga velha", null, null, null, null, null, null, null, null, null, null, null), duplicado);
        assertThat(duplicado.getIcone()).isEqualTo(icone);
    }

    @Test
    @DisplayName("Arquivo exportado antes do ícone continua importando; URL no lugar do ícone é recusada")
    void arquivoSemIcone() throws Exception {
        ObjectNode arquivo = (ObjectNode) json.readTree(json.writeValueAsString(exportacao.exportar(jogo.getId())));
        arquivo.get("itens").forEach(i -> ((ObjectNode) i).remove("icone"));
        Jogo destino = jogoVazio();

        exportacao.importar(destino.getId(), json.treeToValue(arquivo, ConfigImportRequest.class));
        sincronizar();

        assertThat(item(destino.getId(), "Adaga").getIcone()).isNull();

        ((ObjectNode) arquivo.get("itens").get(0)).put("icone", "https://exemplo.com/x.png");
        assertThat(validator.validate(json.treeToValue(arquivo, ConfigImportRequest.class))).isNotEmpty();
    }

    @Test
    @DisplayName("Importar moedas substitui as padrão intactas, com Bronze, Ouro ou Prata no catálogo")
    void importarMoedas() {
        Jogo comBronze = jogoVazio();
        moedaRepository.saveAll(MoedaConfigService.padraoDeJogoNovo(comBronze));
        Jogo comPrata = jogoVazio();
        List<MoedaConfig> naPrata = MoedaConfigService.padrao(comPrata);
        naPrata.forEach(m -> m.setPrecoCatalogo(m.getNome().equals("Prata")));
        moedaRepository.saveAll(naPrata);
        Jogo comOuro = jogoVazio();
        moedaService.criarPadrao(comOuro);
        sincronizar();

        assertThat(moedaService.descartarPadraoIntactas(comBronze)).isTrue();
        assertThat(moedaService.descartarPadraoIntactas(comPrata)).isTrue();
        assertThat(moedaService.descartarPadraoIntactas(comOuro)).isTrue();
    }

    @Test
    @DisplayName("Na edição, ícone vazio apaga e URL continua recusada")
    void iconeVazioApaga() {
        ItemConfig adaga = item(jogo.getId(), "Adaga");
        assertThat(validator.validate(edicaoDoIcone("https://exemplo.com/x.png"))).isNotEmpty();
        ItemConfigUpdateRequest vazio = edicaoDoIcone("");
        assertThat(validator.validate(vazio)).isEmpty();

        itemMapper.updateEntity(vazio, adaga);

        assertThat(adaga.getIcone()).isNull();
    }

    private static ItemConfigUpdateRequest edicaoDoIcone(String icone) {
        return new ItemConfigUpdateRequest(
                null, null, null, null, null, null, null, null, null, null, null, icone);
    }

    private Jogo jogoVazio() {
        Jogo vazio = Jogo.builder().nome("Vazio " + UUID.randomUUID()).jogoAtivo(false).build();
        entityManager.persist(vazio);
        entityManager.persist(JogoParticipante.builder().jogo(vazio).usuario(mestre)
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());
        sincronizar();
        return vazio;
    }

    private ItemConfig item(Long jogoId, String nome) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow();
    }

    private Long equipar(Long fichaId, String nome) {
        FichaItem posse = FichaItem.builder().ficha(entityManager.find(Ficha.class, fichaId))
                .itemConfig(item(jogo.getId(), nome)).nome(nome).build();
        entityManager.persist(posse);
        sincronizar();
        itemService.equiparItem(fichaId, posse.getId(), mestre.getId());
        sincronizar();
        return posse.getId();
    }

    private int aptidao(Long fichaId, String nome) {
        return jdbc.queryForObject("SELECT f.total FROM ficha_aptidoes f JOIN aptidao_config c "
                + "ON c.id = f.aptidao_config_id WHERE f.ficha_id = ? AND c.nome = ?", Integer.class, fichaId, nome);
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
